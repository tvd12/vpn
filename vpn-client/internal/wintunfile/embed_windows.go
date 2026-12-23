//go:build windows

package wintunfile

import _ "embed"

//go:embed wintun.dll
var dll []byte

//go:embed wintun-LICENSE.txt
var license []byte

func Ensure(dir string) error {
	return ensureFiles(dir, map[string][]byte{
		DLLName:     dll,
		LicenseName: license,
	})
}
