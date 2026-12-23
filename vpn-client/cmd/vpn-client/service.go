package main

import (
	"errors"
	"flag"
	"fmt"
	"io"
	"os"
	"path/filepath"

	"vpn-client/internal/config"
)

const (
	serviceName        = "ezyplatform-vpn"
	serviceDisplayName = "EzyPlatform VPN"
	serviceDescription = "Joins this machine to the private network managed by an EzyPlatform site"
)

type serviceSpec struct {
	executable string
	home       string
}

func runInstallService(args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("install-service", flag.ContinueOnError)
	flags.SetOutput(stderr)
	noStart := flags.Bool("no-start", false, "install the service without starting it")
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	if err := checkPrivileges(); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	_, cfg, code := loadHomeConfig(stderr)
	if code != exitOK {
		return code
	}
	if !cfg.IsRegistered() {
		fmt.Fprintln(stderr, "this machine is not registered, run \"vpn-client register\" first")
		return exitAuth
	}
	if serviceInstalled() {
		if err := uninstallService(); err != nil {
			fmt.Fprintln(stderr, "can not remove the old service:", err)
			return exitError
		}
	}
	if pid, running := runningHomePid(); running {
		fmt.Fprintf(stderr, "vpn-client up is running (process %d), run \"vpn-client down\" first\n", pid)
		return exitError
	}
	executable, err := installExecutable()
	if err != nil {
		fmt.Fprintln(stderr, "can not copy the program:", err)
		return exitError
	}
	spec := serviceSpec{executable: executable, home: os.Getenv(config.HomeEnv)}
	if err := installService(spec, !*noStart); err != nil {
		fmt.Fprintln(stderr, "can not install the service:", err)
		return exitError
	}
	fmt.Fprintf(stdout, "installed the %s service (%s)\n", serviceName, executable)
	if *noStart {
		fmt.Fprintln(stdout, "the service starts with the system; it was not started now")
	} else {
		fmt.Fprintln(stdout, "the service is started, check it with \"vpn-client status\"")
	}
	fmt.Fprintln(stdout, "logs:", serviceLogHint())
	return exitOK
}

func runUninstallService(args []string, stdout, stderr io.Writer) int {
	flags := flag.NewFlagSet("uninstall-service", flag.ContinueOnError)
	flags.SetOutput(stderr)
	if err := flags.Parse(args); err != nil {
		return exitUsage
	}
	if err := checkPrivileges(); err != nil {
		fmt.Fprintln(stderr, err)
		return exitError
	}
	if !serviceInstalled() {
		fmt.Fprintln(stdout, "the service is not installed")
		return exitOK
	}
	if err := uninstallService(); err != nil {
		fmt.Fprintln(stderr, "can not remove the service:", err)
		return exitError
	}
	fmt.Fprintf(stdout, "removed the %s service; %s and the files in the config folder are kept\n", serviceName, installedExecutablePath())
	return exitOK
}

func runningHomePid() (int, bool) {
	home, err := config.Home()
	if err != nil {
		return 0, false
	}
	return runningPid(home)
}

func installExecutable() (string, error) {
	source, err := os.Executable()
	if err != nil {
		return "", err
	}
	if resolved, err := filepath.EvalSymlinks(source); err == nil {
		source = resolved
	}
	target := installedExecutablePath()
	if sameFile(source, target) {
		return target, nil
	}
	if err := copyFile(source, target, 0o755); err != nil {
		return "", err
	}
	for _, extra := range extraInstallFiles() {
		from := filepath.Join(filepath.Dir(source), extra)
		if _, err := os.Stat(from); err != nil {
			continue
		}
		if err := copyFile(from, filepath.Join(filepath.Dir(target), extra), 0o644); err != nil {
			return "", err
		}
	}
	return target, nil
}

func sameFile(a, b string) bool {
	infoA, errA := os.Stat(a)
	infoB, errB := os.Stat(b)
	return errA == nil && errB == nil && os.SameFile(infoA, infoB)
}

func copyFile(source, target string, mode os.FileMode) error {
	data, err := os.ReadFile(source)
	if err != nil {
		return err
	}
	if err := os.MkdirAll(filepath.Dir(target), 0o755); err != nil {
		return err
	}
	temp := target + ".tmp"
	if err := os.WriteFile(temp, data, mode); err != nil {
		return err
	}
	if err := os.Chmod(temp, mode); err != nil {
		os.Remove(temp)
		return err
	}
	if err := os.Rename(temp, target); err != nil {
		os.Remove(temp)
		return errors.Join(err, fmt.Errorf("stop the program that uses %s and try again", target))
	}
	return nil
}
