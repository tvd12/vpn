package main

import (
	"errors"
	"fmt"
	"os"
	"path/filepath"
	"strconv"
	"strings"
)

const pidFileName = "vpn-client.pid"

func acquirePidFile(home string) (func(), error) {
	if pid, running := runningPid(home); running {
		return nil, fmt.Errorf("vpn-client is already running (process %d), run \"vpn-client down\" first", pid)
	}
	if err := os.MkdirAll(home, 0o700); err != nil {
		return nil, err
	}
	file := filepath.Join(home, pidFileName)
	if err := os.WriteFile(file, []byte(strconv.Itoa(os.Getpid())+"\n"), 0o600); err != nil {
		return nil, err
	}
	return func() {
		if pid, _ := readPid(file); pid == os.Getpid() {
			os.Remove(file)
		}
	}, nil
}

func runningPid(home string) (int, bool) {
	file := filepath.Join(home, pidFileName)
	pid, err := readPid(file)
	if err != nil {
		return 0, false
	}
	if pid == os.Getpid() || !processAlive(pid) {
		os.Remove(file)
		return 0, false
	}
	return pid, true
}

func readPid(file string) (int, error) {
	data, err := os.ReadFile(file)
	if err != nil {
		return 0, err
	}
	pid, err := strconv.Atoi(strings.TrimSpace(string(data)))
	if err != nil || pid <= 0 {
		return 0, errors.New("invalid pid file")
	}
	return pid, nil
}
