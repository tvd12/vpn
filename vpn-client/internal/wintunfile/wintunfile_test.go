package wintunfile

import (
	"os"
	"path/filepath"
	"testing"
	"time"
)

func TestFilesAreWrittenOnceAndReplacedWhenDifferent(t *testing.T) {
	dir := t.TempDir()
	files := map[string][]byte{DLLName: []byte("dll-1"), LicenseName: []byte("license")}
	if err := ensureFiles(dir, files); err != nil {
		t.Fatal(err)
	}
	dllFile := filepath.Join(dir, DLLName)
	old := time.Now().Add(-time.Hour)
	os.Chtimes(dllFile, old, old)
	if err := ensureFiles(dir, files); err != nil {
		t.Fatal(err)
	}
	if info, _ := os.Stat(dllFile); !info.ModTime().Equal(old) {
		t.Fatal("an identical file must not be written again (it may be loaded by a running tunnel)")
	}
	files[DLLName] = []byte("dll-2")
	if err := ensureFiles(dir, files); err != nil {
		t.Fatal(err)
	}
	if data, _ := os.ReadFile(dllFile); string(data) != "dll-2" {
		t.Fatal("a different file must be replaced by the embedded one")
	}
	if data, _ := os.ReadFile(filepath.Join(dir, LicenseName)); string(data) != "license" {
		t.Fatal("the license notice must be written next to the dll")
	}
	if _, err := os.Stat(dllFile + ".tmp"); !os.IsNotExist(err) {
		t.Fatal("no temporary file must be left")
	}
}
