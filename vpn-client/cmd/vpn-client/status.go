package main

import (
	"context"
	"flag"
	"fmt"
	"io"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
)

func runStatus(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("status", flag.ContinueOnError)
	flags.SetOutput(stderr)
	offline := flags.Bool("offline", false, "only show the saved state, do not ask the site")
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	home, cfg, code := loadHomeConfig(stderr)
	if code != exitOK {
		return code
	}
	fmt.Fprintf(stdout, "home:          %s\n", home)
	fmt.Fprintf(stdout, "site:          %s\n", valueOrDash(cfg.SiteURL))
	fmt.Fprintf(stdout, "admin login:   %s\n", adminLoginStatus(cfg))
	if pid, running := runningPid(home); running {
		fmt.Fprintf(stdout, "tunnel:        up (process %d, udp port %d)\n", pid, cfg.ListenPort)
	} else {
		fmt.Fprintln(stdout, "tunnel:        down")
	}
	if serviceInstalled() {
		fmt.Fprintf(stdout, "service:       installed (%s)\n", serviceLogHint())
	} else {
		fmt.Fprintln(stdout, "service:       not installed")
	}
	if !cfg.IsRegistered() {
		fmt.Fprintln(stdout, "device:        not registered, run \"vpn-client register\"")
		return exitOK
	}
	result := exitOK
	remote := "not checked"
	if !*offline {
		remote, result = refreshDevice(ctx, home, cfg, stderr)
	}
	device := cfg.Device
	fmt.Fprintf(stdout, "device:        %d (%s)\n", device.ID, valueOrDash(device.Name))
	fmt.Fprintf(stdout, "status:        %s\n", valueOrDash(device.Status))
	fmt.Fprintf(stdout, "site check:    %s\n", remote)
	fmt.Fprintf(stdout, "address:       %s\n", valueOrDash(device.Ipv4Address))
	fmt.Fprintf(stdout, "network:       %s\n", valueOrDash(device.NetworkCidr))
	fmt.Fprintf(stdout, "mtu:           %d\n", device.Mtu)
	fmt.Fprintf(stdout, "poll interval: %ds\n", device.PollIntervalSeconds)
	fmt.Fprintf(stdout, "device token:  %s\n", expiryText(device.TokenExpiredAt))
	if key, found, err := config.LoadPrivateKey(home); err == nil && found {
		if public, err := key.PublicKey(); err == nil {
			fmt.Fprintf(stdout, "public key:    %s\n", public)
		}
	}
	return result
}

func refreshDevice(ctx context.Context, home string, cfg *config.Config, stderr io.Writer) (string, int) {
	ctx, cancel := context.WithTimeout(ctx, 15*time.Second)
	defer cancel()
	answer, err := api.NewClient(cfg.SiteURL, toolName+"/"+version).Me(ctx, cfg.Device.Token)
	if err != nil {
		if api.IsUnauthorized(err) {
			return "rejected: the device was revoked or its token expired, run \"vpn-client register --force\"", exitAuth
		}
		if api.IsForbidden(err) {
			cfg.Device.Status = "DISABLED"
			config.Save(home, cfg)
			return "the device is disabled by an admin", exitAuth
		}
		return "failed: " + err.Error(), exitError
	}
	cfg.Device.NetworkID = answer.NetworkID
	cfg.Device.Name = answer.Name
	cfg.Device.Status = answer.Status
	cfg.Device.Ipv4Address = answer.Ipv4Address
	if err := config.Save(home, cfg); err != nil {
		fmt.Fprintln(stderr, err)
		return "ok", exitError
	}
	return "ok", exitOK
}

func adminLoginStatus(cfg *config.Config) string {
	if cfg.AdminAccessToken == "" {
		return "no"
	}
	if !cfg.HasValidAdminToken(time.Now()) {
		return "expired"
	}
	return "yes, " + expiryText(cfg.AdminAccessTokenExpiredAt)
}

func expiryText(expiredAtMillis int64) string {
	if expiredAtMillis <= 0 {
		return "no expiry"
	}
	expiredAt := time.UnixMilli(expiredAtMillis)
	if time.Now().After(expiredAt) {
		return "expired at " + expiredAt.Format("2006-01-02 15:04")
	}
	return "expires at " + expiredAt.Format("2006-01-02 15:04")
}

func valueOrDash(value string) string {
	if value == "" {
		return "-"
	}
	return value
}
