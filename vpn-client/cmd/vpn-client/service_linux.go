package main

import (
	"errors"
	"os"
)

const systemdUnitFile = "/etc/systemd/system/" + serviceName + ".service"

func installedExecutablePath() string {
	return "/usr/local/bin/vpn-client"
}

func extraInstallFiles() []string {
	return nil
}

func serviceInstalled() bool {
	_, err := os.Stat(systemdUnitFile)
	return err == nil
}

func installService(spec serviceSpec, start bool) error {
	if _, err := os.Stat("/run/systemd/system"); err != nil {
		return errors.New("systemd is not running on this machine, start \"vpn-client up\" with your init system")
	}
	if err := os.WriteFile(systemdUnitFile, []byte(systemdUnit(spec)), 0o644); err != nil {
		return err
	}
	if err := runSystemCommand("systemctl", "daemon-reload"); err != nil {
		return err
	}
	if start {
		return runSystemCommand("systemctl", "enable", "--now", serviceName)
	}
	return runSystemCommand("systemctl", "enable", serviceName)
}

func uninstallService() error {
	stopErr := runSystemCommand("systemctl", "disable", "--now", serviceName)
	if err := os.Remove(systemdUnitFile); err != nil && !os.IsNotExist(err) {
		return errors.Join(stopErr, err)
	}
	return runSystemCommand("systemctl", "daemon-reload")
}

func serviceLogHint() string {
	return "journalctl -u " + serviceName + " -f"
}
