package wintunfile

import (
	"bytes"
	"fmt"
	"os"
	"path/filepath"
)

const (
	DLLName     = "wintun.dll"
	LicenseName = "wintun-LICENSE.txt"
)

func ensureFiles(dir string, files map[string][]byte) error {
	for name, data := range files {
		if err := writeIfDifferent(filepath.Join(dir, name), data); err != nil {
			return err
		}
	}
	return nil
}

func writeIfDifferent(file string, data []byte) error {
	current, err := os.ReadFile(file)
	if err == nil && bytes.Equal(current, data) {
		return nil
	}
	temp := file + ".tmp"
	if err := os.WriteFile(temp, data, 0o644); err != nil {
		return fmt.Errorf("can not write %s: %w", file, err)
	}
	if err := os.Rename(temp, file); err != nil {
		os.Remove(temp)
		return fmt.Errorf("can not replace %s (stop the program that uses it and try again): %w", file, err)
	}
	return nil
}
