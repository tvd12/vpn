package main

import (
	"context"
	"flag"
	"fmt"
	"io"
	"os"
	"runtime"
	"strings"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
	"vpn-client/internal/wgkey"
)

const enrollmentKeyEnv = "VPN_CLIENT_ENROLLMENT_KEY"

func runRegister(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("register", flag.ContinueOnError)
	flags.SetOutput(stderr)
	site := flags.String("site", "", "admin URL of the EzyPlatform site, default the site of the last login")
	name := flags.String("name", "", "name of this machine on the site, default the host name")
	enrollmentKey := flags.String("enrollment-key", "", "enrollment key created by an admin, prefer the "+enrollmentKeyEnv+" environment variable")
	force := flags.Bool("force", false, "register again with a new key even if this machine is already registered")
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	home, cfg, code := loadHomeConfig(stderr)
	if code != exitOK {
		return code
	}
	siteURL, err := resolveSiteURL(*site, cfg)
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitUsage
	}
	if cfg.IsRegistered() && !*force {
		fmt.Fprintf(stdout, "this machine is already registered on %s as device %d (%s), use --force to register again\n", cfg.SiteURL, cfg.Device.ID, cfg.Device.Ipv4Address)
		return exitOK
	}
	key := strings.TrimSpace(*enrollmentKey)
	if key == "" {
		key = strings.TrimSpace(os.Getenv(enrollmentKeyEnv))
	}
	useAdminToken := key == ""
	if useAdminToken && (!cfg.HasValidAdminToken(time.Now()) || cfg.SiteURL != siteURL) {
		fmt.Fprintf(stderr, "not logged in to %s, run \"vpn-client login --site %s\" first, or pass an enrollment key in %s\n", siteURL, siteURL, enrollmentKeyEnv)
		return exitAuth
	}
	privateKey, err := registrationPrivateKey(home, *force)
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	publicKey, err := privateKey.PublicKey()
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	request := api.RegisterRequest{
		Name:         strings.TrimSpace(*name),
		Hostname:     hostName(),
		Os:           runtime.GOOS + "/" + runtime.GOARCH,
		AgentVersion: version,
		PublicKey:    publicKey.String(),
	}
	client := api.NewClient(siteURL, toolName+"/"+version)
	var answer *api.RegisterResponse
	if useAdminToken {
		answer, err = client.Register(ctx, cfg.AdminAccessToken, request)
	} else {
		answer, err = client.Enroll(ctx, key, request)
	}
	if err != nil {
		fmt.Fprintln(stderr, "register failed:", err)
		if api.IsUnauthorized(err) {
			if useAdminToken {
				cfg.ClearAdminToken()
				config.Save(home, cfg)
				fmt.Fprintln(stderr, "the admin login expired, run \"vpn-client login\" again")
			} else {
				fmt.Fprintln(stderr, "the enrollment key is wrong, expired, disabled or already used")
			}
			return exitAuth
		}
		if api.IsForbidden(err) {
			fmt.Fprintln(stderr, "your admin account is not allowed to manage the VPN on this site")
			return exitAuth
		}
		return exitError
	}
	if err := config.SavePrivateKey(home, privateKey); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	cfg.SiteURL = siteURL
	cfg.Device = &config.Device{
		ID:                  answer.DeviceID,
		Name:                answer.Name,
		Status:              answer.Status,
		Ipv4Address:         answer.Ipv4Address,
		NetworkCidr:         answer.NetworkCidr,
		Mtu:                 answer.Mtu,
		StunServers:         answer.StunServers,
		PollIntervalSeconds: answer.PollIntervalSeconds,
		Token:               answer.DeviceToken,
		TokenIssuedAt:       time.Now().UnixMilli(),
		TokenExpiredAt:      answer.DeviceTokenExpiredAt,
	}
	cfg.ClearAdminToken()
	if err := config.Save(home, cfg); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	fmt.Fprintf(stdout, "registered as device %d (%s), address %s in %s\n", answer.DeviceID, answer.Name, answer.Ipv4Address, answer.NetworkCidr)
	if answer.Status == "PENDING" {
		fmt.Fprintln(stdout, "the device waits for an admin to approve it on the VPN > Devices page")
	}
	fmt.Fprintln(stdout, "the admin access token was removed, vpn-client now uses its own device token")
	return exitOK
}

func registrationPrivateKey(home string, force bool) (wgkey.Key, error) {
	if !force {
		key, found, err := config.LoadPrivateKey(home)
		if err != nil {
			return wgkey.Key{}, err
		}
		if found {
			return key, nil
		}
	}
	return wgkey.GeneratePrivateKey()
}
