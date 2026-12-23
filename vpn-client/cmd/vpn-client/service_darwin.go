package main

import (
	"os"
)

const (
	launchdPlistFile = "/Library/LaunchDaemons/" + launchdLabel + ".plist"
	launchdLogFile   = "/var/log/ezyplatform-vpn.log"
)

func installedExecutablePath() string {
	return "/usr/local/bin/vpn-client"
}

func extraInstallFiles() []string {
	return nil
}

func serviceInstalled() bool {
	_, err := os.Stat(launchdPlistFile)
	return err == nil
}

func installService(spec serviceSpec, start bool) error {
	if err := os.WriteFile(launchdPlistFile, []byte(launchdPlist(spec, launchdLogFile)), 0o644); err != nil {
		return err
	}
	if !start {
		return nil
	}
	runSystemCommand("launchctl", "enable", "system/"+launchdLabel)
	return runSystemCommand("launchctl", "bootstrap", "system", launchdPlistFile)
}

func uninstallService() error {
	runSystemCommand("launchctl", "bootout", "system/"+launchdLabel)
	if err := os.Remove(launchdPlistFile); err != nil && !os.IsNotExist(err) {
		return err
	}
	return nil
}

func serviceLogHint() string {
	return "tail -f " + launchdLogFile
}
