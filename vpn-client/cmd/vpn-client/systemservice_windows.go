//go:build windows

package main

import (
	"context"
	"io"
	"os"
	"path/filepath"

	"golang.org/x/sys/windows/svc"

	"vpn-client/internal/config"
)

const serviceLogFileName = "vpn-client.log"

func windowsServiceHome() (string, error) {
	return config.Home()
}

func runAsSystemService(ctx context.Context, body func(context.Context, io.Writer) int) (bool, int) {
	isService, err := svc.IsWindowsService()
	if err != nil || !isService {
		return false, exitOK
	}
	output := io.Discard
	if home, err := windowsServiceHome(); err == nil {
		if err := os.MkdirAll(home, 0o700); err == nil {
			if file, err := os.OpenFile(
				filepath.Join(home, serviceLogFileName),
				os.O_CREATE|os.O_APPEND|os.O_WRONLY,
				0o600,
			); err == nil {
				defer file.Close()
				output = file
			}
		}
	}
	handler := &windowsService{ctx: ctx, body: body, output: output}
	if err := svc.Run(windowsServiceName, handler); err != nil {
		return true, exitError
	}
	return true, handler.code
}

type windowsService struct {
	ctx    context.Context
	body   func(context.Context, io.Writer) int
	output io.Writer
	code   int
}

func (s *windowsService) Execute(_ []string, requests <-chan svc.ChangeRequest, status chan<- svc.Status) (bool, uint32) {
	status <- svc.Status{State: svc.StartPending}
	ctx, cancel := context.WithCancel(s.ctx)
	defer cancel()
	done := make(chan int, 1)
	go func() {
		done <- s.body(ctx, s.output)
	}()
	status <- svc.Status{State: svc.Running, Accepts: svc.AcceptStop | svc.AcceptShutdown}
	for {
		select {
		case code := <-done:
			s.code = code
			status <- svc.Status{State: svc.StopPending}
			return code != exitOK, uint32(code)
		case request := <-requests:
			switch request.Cmd {
			case svc.Interrogate:
				status <- request.CurrentStatus
			case svc.Stop, svc.Shutdown:
				status <- svc.Status{State: svc.StopPending}
				cancel()
				s.code = <-done
				return false, 0
			}
		}
	}
}
