//go:build !windows

package main

import (
	"context"
	"io"
)

func runAsSystemService(context.Context, func(context.Context, io.Writer) int) (bool, int) {
	return false, exitOK
}
