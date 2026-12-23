package main

import (
	"context"
	"fmt"
	"io"
	"os"
	"os/signal"
	"strings"
	"syscall"
)

const (
	toolName = "vpn-client"
	version  = "0.0.1"
)

const (
	exitOK = iota
	exitError
	exitUsage
	exitAuth
)

func main() {
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	code := run(ctx, os.Args[1:], os.Stdout, os.Stderr)
	stop()
	os.Exit(code)
}

func run(ctx context.Context, args []string, stdout, stderr io.Writer) int {
	if len(args) == 0 {
		return runStatus(ctx, args, stdout, stderr)
	}
	switch args[0] {
	case "login":
		return runLogin(ctx, args[1:], stdout, stderr)
	case "logout":
		return runLogout(args[1:], stdout, stderr)
	case "register":
		return runRegister(ctx, args[1:], stdout, stderr)
	case "status":
		return runStatus(ctx, args[1:], stdout, stderr)
	case "up":
		return runUp(ctx, args[1:], stdout, stderr)
	case "down":
		return runDown(args[1:], stdout, stderr)
	case "rotate-key":
		return runRotateKey(ctx, args[1:], stdout, stderr)
	case "install-service":
		return runInstallService(args[1:], stdout, stderr)
	case "uninstall-service":
		return runUninstallService(args[1:], stdout, stderr)
	case "version", "-version", "--version":
		fmt.Fprintln(stdout, toolName+" "+version)
		return exitOK
	case "help", "-h", "-help", "--help":
		printUsage(stdout)
		return exitOK
	}
	if strings.HasPrefix(args[0], "-") {
		return runStatus(ctx, args, stdout, stderr)
	}
	fmt.Fprintf(stderr, "unknown command: %s\n\n", args[0])
	printUsage(stderr)
	return exitUsage
}

func printUsage(w io.Writer) {
	fmt.Fprint(w, `Usage: vpn-client [command] [options]

Joins this machine to the private network (WireGuard) managed by an EzyPlatform site.

Commands:
  login     log in to the admin of the site with EzyLogin CLI login
  logout    forget the admin access token saved on this machine
  register  create the WireGuard key and register this machine on the site
  status    show the site, the device and its state on the site
  up        bring the tunnel up and keep the peers in sync with the site, until stopped
  down      stop the running "vpn-client up"
  rotate-key  replace the WireGuard key of this machine (the running "vpn-client up" does it at its next sync)
  install-service    install and start vpn-client as a system service (systemd, launchd, Windows service)
  uninstall-service  stop and remove the system service
  version   print the version

Without a command (or with only options), vpn-client runs "status".
Run "vpn-client <command> -h" for the options of a command.

Files are kept in /etc/ezyplatform-vpn (Linux), /Library/Application Support/EzyPlatform VPN
(macOS), %ProgramData%\EzyPlatform VPN (Windows) or VPN_CLIENT_HOME: config.json and
private.key, both readable by the owner only.
`)
}
