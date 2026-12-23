package main

import (
	"context"
	"crypto/rand"
	"errors"
	"flag"
	"fmt"
	"io"
	"log"
	"math/big"
	"net"
	"os"
	"path/filepath"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
	"vpn-client/internal/keyrotation"
	"vpn-client/internal/runner"
	"vpn-client/internal/wg"
	"vpn-client/internal/wgkey"
	"vpn-client/internal/wintunfile"
)

const (
	minListenPort  = 40000
	listenPortSpan = 20000
)

func runUp(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("up", flag.ContinueOnError)
	flags.SetOutput(stderr)
	verbose := flags.Bool("verbose", false, "print the WireGuard debug log")
	service := flags.Bool("service", false, "run as the system service: a revoked or disabled device exits with 0 so the service is not restarted")
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	if *service {
		if handled, code := runAsSystemService(ctx, func(ctx context.Context, output io.Writer) int {
			return serviceExitCode(startUp(ctx, *verbose, output, output))
		}); handled {
			return code
		}
		return serviceExitCode(startUp(ctx, *verbose, stdout, stderr))
	}
	return startUp(ctx, *verbose, stdout, stderr)
}

func serviceExitCode(code int) int {
	if code == exitAuth {
		return exitOK
	}
	return code
}

func startUp(ctx context.Context, verbose bool, stdout, stderr io.Writer) int {
	if err := checkPrivileges(); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	home, cfg, code := loadHomeConfig(stderr)
	if code != exitOK {
		return code
	}
	if !cfg.IsRegistered() {
		fmt.Fprintln(stderr, "this machine is not registered, run \"vpn-client register\" first")
		return exitAuth
	}
	_, network, err := net.ParseCIDR(cfg.Device.NetworkCidr)
	if err != nil {
		fmt.Fprintf(stderr, "invalid network %q, run \"vpn-client register --force\"\n", cfg.Device.NetworkCidr)
		return exitError
	}
	release, err := acquirePidFile(home)
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	defer release()
	client := api.NewClient(cfg.SiteURL, toolName+"/"+version)
	if promoted, err := keyrotation.Recover(ctx, home, client, cfg.Device.Token); err != nil {
		fmt.Fprintln(stderr, "can not finish the last key rotation, keeping the current key:", err)
	} else if promoted {
		fmt.Fprintln(stdout, "finished the last key rotation")
	}
	privateKey, found, err := config.LoadPrivateKey(home)
	if err != nil || !found {
		fmt.Fprintln(stderr, "the private key is missing, run \"vpn-client register --force\"", err)
		return exitError
	}
	logger := log.New(stdout, "", log.LstdFlags)
	if cfg.ListenPort == 0 {
		cfg.ListenPort = randomListenPort()
	}
	if err := ensureTunDriver(); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	tunnel, err := wg.Start(wg.Config{
		PrivateKey:  privateKey,
		ListenPort:  cfg.ListenPort,
		Address:     cfg.Device.Ipv4Address,
		NetworkCidr: cfg.Device.NetworkCidr,
		Mtu:         cfg.Device.Mtu,
		Verbose:     verbose,
	})
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	defer tunnel.Close()
	if port, err := tunnel.ListenPort(); err == nil && port != cfg.ListenPort {
		logger.Printf("port %d is busy, listening on %d", cfg.ListenPort, port)
		cfg.ListenPort = port
	}
	if err := config.Save(home, cfg); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	logger.Printf(
		"%s is up: %s in %s, udp port %d, site %s",
		tunnel.Name(), cfg.Device.Ipv4Address, cfg.Device.NetworkCidr, cfg.ListenPort, cfg.SiteURL,
	)
	r := runner.New(
		client,
		tunnel,
		runner.Options{
			DeviceToken:     cfg.Device.Token,
			TokenIssuedAt:   millisToTime(cfg.Device.TokenIssuedAt),
			TokenExpiredAt:  millisToTime(cfg.Device.TokenExpiredAt),
			Mtu:             cfg.Device.Mtu,
			ListenPort:      cfg.ListenPort,
			PollInterval:    time.Duration(cfg.Device.PollIntervalSeconds) * time.Second,
			StunServers:     cfg.Device.StunServers,
			TunnelInterface: tunnel.Name(),
			Network:         network,
			Logger:          logger,
			RotateKey: func(ctx context.Context, deviceToken string) (wgkey.Key, error) {
				if !config.TakeKeyRotationRequest(home) {
					return wgkey.Key{}, nil
				}
				logger.Print("rotating the WireGuard key")
				return keyrotation.Rotate(ctx, home, client, deviceToken)
			},
			OnTokenRenewed: func(token string, issuedAt, expiredAt time.Time) {
				cfg.Device.Token = token
				cfg.Device.TokenIssuedAt = issuedAt.UnixMilli()
				cfg.Device.TokenExpiredAt = expiredAt.UnixMilli()
				if err := config.Save(home, cfg); err != nil {
					logger.Printf("can not save the new device token, the old one stops working in 24 hours: %v", err)
				}
			},
			OnSettingsChanged: func(settings runner.Settings) {
				cfg.Device.Mtu = settings.Mtu
				cfg.Device.StunServers = settings.StunServers
				cfg.Device.PollIntervalSeconds = int(settings.PollInterval / time.Second)
				if err := config.Save(home, cfg); err != nil {
					logger.Printf("can not save the new settings: %v", err)
				}
			},
			OnStatusChanged: func(status string) {
				if status == "PENDING" {
					logger.Print("waiting for an admin to approve this device on the VPN > Devices page")
				}
				cfg.Device.Status = status
				if err := config.Save(home, cfg); err != nil {
					logger.Printf("can not save the status: %v", err)
				}
			},
		},
	)
	err = r.Run(ctx)
	logger.Printf("%s is down", tunnel.Name())
	if errors.Is(err, runner.ErrDeviceRevoked) || errors.Is(err, runner.ErrDeviceDisabled) {
		fmt.Fprintln(stderr, err)
		return exitAuth
	}
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	return exitOK
}

func runDown(args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("down", flag.ContinueOnError)
	flags.SetOutput(stderr)
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	home, err := config.Home()
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	pid, running := runningPid(home)
	if !running {
		fmt.Fprintln(stdout, "vpn-client is not running")
		return exitOK
	}
	if err := stopProcess(pid); err != nil {
		fmt.Fprintln(stderr, "can not stop process", pid, err)
		return exitError
	}
	for i := 0; i < 50; i++ {
		if _, running := runningPid(home); !running {
			fmt.Fprintln(stdout, "vpn-client stopped")
			return exitOK
		}
		time.Sleep(200 * time.Millisecond)
	}
	fmt.Fprintln(stderr, "vpn-client did not stop in 10 seconds")
	return exitError
}

func randomListenPort() int {
	value, err := rand.Int(rand.Reader, big.NewInt(listenPortSpan))
	if err != nil {
		return minListenPort
	}
	return minListenPort + int(value.Int64())
}

func millisToTime(value int64) time.Time {
	if value <= 0 {
		return time.Time{}
	}
	return time.UnixMilli(value)
}

func ensureTunDriver() error {
	executable, err := os.Executable()
	if err != nil {
		return err
	}
	return wintunfile.Ensure(filepath.Dir(executable))
}
