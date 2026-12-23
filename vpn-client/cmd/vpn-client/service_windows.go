//go:build windows

package main

import (
	"errors"
	"os"
	"path/filepath"
	"time"

	"golang.org/x/sys/windows/svc"
	"golang.org/x/sys/windows/svc/mgr"
)

const windowsServiceName = "EzyPlatformVPN"

func installedExecutablePath() string {
	programFiles := os.Getenv("ProgramFiles")
	if programFiles == "" {
		programFiles = `C:\Program Files`
	}
	return filepath.Join(programFiles, serviceDisplayName, "vpn-client.exe")
}

func extraInstallFiles() []string {
	return []string{"wintun.dll"}
}

func serviceInstalled() bool {
	manager, err := mgr.Connect()
	if err != nil {
		return false
	}
	defer manager.Disconnect()
	service, err := manager.OpenService(windowsServiceName)
	if err != nil {
		return false
	}
	service.Close()
	return true
}

func installService(spec serviceSpec, start bool) error {
	if _, err := os.Stat(filepath.Join(filepath.Dir(spec.executable), "wintun.dll")); err != nil {
		return errors.New("wintun.dll is missing, put it next to vpn-client.exe (https://www.wintun.net) and run install-service again")
	}
	manager, err := mgr.Connect()
	if err != nil {
		return err
	}
	defer manager.Disconnect()
	service, err := manager.CreateService(
		windowsServiceName,
		spec.executable,
		mgr.Config{
			DisplayName: serviceDisplayName,
			Description: serviceDescription,
			StartType:   mgr.StartAutomatic,
		},
		"up", "--service",
	)
	if err != nil {
		return err
	}
	defer service.Close()
	if err := service.SetRecoveryActions(
		[]mgr.RecoveryAction{
			{Type: mgr.ServiceRestart, Delay: 5 * time.Second},
			{Type: mgr.ServiceRestart, Delay: 30 * time.Second},
		},
		uint32((24 * time.Hour).Seconds()),
	); err != nil {
		return err
	}
	if !start {
		return nil
	}
	return service.Start()
}

func uninstallService() error {
	manager, err := mgr.Connect()
	if err != nil {
		return err
	}
	defer manager.Disconnect()
	service, err := manager.OpenService(windowsServiceName)
	if err != nil {
		return err
	}
	defer service.Close()
	if status, err := service.Query(); err == nil && status.State != svc.Stopped {
		service.Control(svc.Stop)
		deadline := time.Now().Add(15 * time.Second)
		for time.Now().Before(deadline) {
			status, err := service.Query()
			if err != nil || status.State == svc.Stopped {
				break
			}
			time.Sleep(300 * time.Millisecond)
		}
	}
	return service.Delete()
}

func serviceLogHint() string {
	home, err := windowsServiceHome()
	if err != nil {
		return "vpn-client.log in the config folder"
	}
	return filepath.Join(home, serviceLogFileName)
}
