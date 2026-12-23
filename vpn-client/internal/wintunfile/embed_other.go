//go:build !windows

package wintunfile

func Ensure(string) error {
	return nil
}
