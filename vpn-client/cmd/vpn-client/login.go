package main

import (
	"context"
	"flag"
	"fmt"
	"io"
	"os"

	"vpn-client/internal/config"
	"vpn-client/internal/ezylogin"
)

func runLogin(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("login", flag.ContinueOnError)
	flags.SetOutput(stderr)
	site := flags.String("site", "", "admin URL of the EzyPlatform site, for example https://admin.example.com")
	noBrowser := flags.Bool("no-browser", false, "only print the login URL, do not open a browser")
	port := flags.Int("port", 0, "local port that receives the login callback, 0 picks a free port")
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
	cfg.EnsureLoginDeviceID()
	token, err := ezylogin.Login(ctx, ezylogin.Options{
		SiteURL:    siteURL,
		TokenPath:  ezylogin.AdminTokenPath,
		ClientName: toolName + "@" + hostName(),
		DeviceID:   cfg.LoginDeviceID,
		NoBrowser:  *noBrowser,
		Port:       *port,
		Out:        stdout,
	})
	if err != nil {
		fmt.Fprintln(stderr, "login failed:", err)
		return exitAuth
	}
	if cfg.SiteURL != "" && cfg.SiteURL != siteURL && cfg.IsRegistered() {
		fmt.Fprintf(stderr, "this machine is registered on %s, run \"vpn-client register --force\" to move it to %s\n", cfg.SiteURL, siteURL)
	}
	cfg.SiteURL = siteURL
	cfg.AdminAccessToken = token.AccessToken
	cfg.AdminAccessTokenExpiredAt = token.AccessTokenExpiredAt
	if err := config.Save(home, cfg); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	fmt.Fprintf(stdout, "logged in to %s, run \"vpn-client register\" to add this machine\n", siteURL)
	return exitOK
}

func runLogout(args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("logout", flag.ContinueOnError)
	flags.SetOutput(stderr)
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	home, cfg, code := loadHomeConfig(stderr)
	if code != exitOK {
		return code
	}
	cfg.ClearAdminToken()
	if err := config.Save(home, cfg); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	fmt.Fprintln(stdout, "the admin access token was removed from this machine")
	fmt.Fprintln(stdout, "the login session stays on the site until an admin logs it out in EzyLogin > User sessions")
	return exitOK
}

func loadHomeConfig(stderr io.Writer) (string, *config.Config, int) {
	home, err := config.Home()
	if err != nil {
		fmt.Fprintln(stderr, err)
		return "", nil, exitError
	}
	cfg, err := config.Load(home)
	if err != nil {
		fmt.Fprintln(stderr, err)
		return "", nil, exitError
	}
	return home, cfg, exitOK
}

func resolveSiteURL(flagValue string, cfg *config.Config) (string, error) {
	value := flagValue
	if value == "" {
		value = cfg.SiteURL
	}
	if value == "" {
		return "", fmt.Errorf("missing --site")
	}
	return config.NormalizeSiteURL(value)
}

func hostName() string {
	name, err := os.Hostname()
	if err != nil || name == "" {
		return "unknown"
	}
	return name
}
