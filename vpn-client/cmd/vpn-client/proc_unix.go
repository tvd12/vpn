//go:build !windows

package main

import (
	"errors"
	"os"
	"syscall"
)

func checkPrivileges() error {
	if os.Geteuid() != 0 {
		return errors.New("vpn-client up must run as root to create the network interface (sudo vpn-client up)")
	}
	return nil
}

func processAlive(pid int) bool {
	process, err := os.FindProcess(pid)
	if err != nil {
		return false
	}
	err = process.Signal(syscall.Signal(0))
	return err == nil || errors.Is(err, syscall.EPERM)
}

func stopProcess(pid int) error {
	process, err := os.FindProcess(pid)
	if err != nil {
		return err
	}
	return process.Signal(syscall.SIGTERM)
}
