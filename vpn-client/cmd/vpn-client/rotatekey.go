package main

import (
	"context"
	"flag"
	"fmt"
	"io"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
	"vpn-client/internal/keyrotation"
)

const (
	rotateKeyTimeout  = 30 * time.Second
	rotateKeyWaitTail = 15 * time.Second
)

func runRotateKey(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("rotate-key", flag.ContinueOnError)
	flags.SetOutput(stderr)
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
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
	if _, running := runningPid(home); running {
		return requestRunningKeyRotation(ctx, home, cfg, stdout, stderr)
	}
	ctx, cancel := context.WithTimeout(ctx, rotateKeyTimeout)
	defer cancel()
	client := api.NewClient(cfg.SiteURL, toolName+"/"+version)
	privateKey, err := keyrotation.Rotate(ctx, home, client, cfg.Device.Token)
	if err != nil && privateKey.IsZero() {
		if api.IsUnauthorized(err) {
			fmt.Fprintln(stderr, "the site no longer accepts this device, run \"vpn-client register --force\"")
			return exitAuth
		}
		if api.IsForbidden(err) {
			fmt.Fprintln(stderr, "the device is disabled by an admin")
			return exitAuth
		}
		fmt.Fprintln(stderr, "the key was not changed:", err)
		return exitError
	}
	if err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	publicKey, _ := privateKey.PublicKey()
	fmt.Fprintf(stdout, "new public key: %s\n", publicKey)
	fmt.Fprintln(stdout, "the next \"vpn-client up\" uses it, peers learn it at their next sync")
	return exitOK
}

func requestRunningKeyRotation(ctx context.Context, home string, cfg *config.Config, stdout, stderr io.Writer) int {
	if err := config.RequestKeyRotation(home); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	wait := time.Duration(cfg.Device.PollIntervalSeconds)*time.Second + rotateKeyWaitTail
	fmt.Fprintf(stdout, "asked the running vpn-client to rotate the key, waiting up to %s\n", wait)
	deadline := time.Now().Add(wait)
	for time.Now().Before(deadline) {
		if !config.HasKeyRotationRequest(home) {
			fmt.Fprintln(stdout, "the running vpn-client took the request, its log shows the result")
			return exitOK
		}
		select {
		case <-ctx.Done():
			return exitOK
		case <-time.After(500 * time.Millisecond):
		}
	}
	fmt.Fprintln(stdout, "the request is saved, the running vpn-client rotates the key at its next sync")
	return exitOK
}
