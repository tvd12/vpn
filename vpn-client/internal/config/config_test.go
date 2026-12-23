package config

import (
	"os"
	"path/filepath"
	"runtime"
	"testing"
	"time"

	"vpn-client/internal/wgkey"
)

func TestSaveAndLoadKeepsDeviceAndKey(t *testing.T) {
	home := filepath.Join(t.TempDir(), "vpn")
	value := &Config{
		SiteURL: "https://admin.example.com",
		Device: &Device{
			ID:          7,
			Ipv4Address: "100.64.0.7",
			Token:       "vpnd_x",
		},
	}
	if err := Save(home, value); err != nil {
		t.Fatal(err)
	}
	key, _ := wgkey.GeneratePrivateKey()
	if err := SavePrivateKey(home, key); err != nil {
		t.Fatal(err)
	}
	loaded, err := Load(home)
	if err != nil {
		t.Fatal(err)
	}
	if !loaded.IsRegistered() || loaded.Device.ID != 7 || loaded.Device.Ipv4Address != "100.64.0.7" {
		t.Fatalf("device not kept: %+v", loaded.Device)
	}
	loadedKey, found, err := LoadPrivateKey(home)
	if err != nil || !found || loadedKey != key {
		t.Fatalf("private key not kept: found=%v err=%v", found, err)
	}
	if runtime.GOOS != "windows" {
		for _, name := range []string{configFileName, keyFileName} {
			info, err := os.Stat(filepath.Join(home, name))
			if err != nil {
				t.Fatal(err)
			}
			if info.Mode().Perm() != 0o600 {
				t.Fatalf("%s must be 600, got %o", name, info.Mode().Perm())
			}
		}
	}
}

func TestLoadMissingConfigIsEmpty(t *testing.T) {
	loaded, err := Load(t.TempDir())
	if err != nil {
		t.Fatal(err)
	}
	if loaded.IsRegistered() || loaded.SiteURL != "" {
		t.Fatalf("expected an empty config: %+v", loaded)
	}
	if _, found, err := LoadPrivateKey(t.TempDir()); found || err != nil {
		t.Fatalf("expected no key, found=%v err=%v", found, err)
	}
}

func TestAdminTokenExpiry(t *testing.T) {
	now := time.Now()
	value := &Config{AdminAccessToken: "t", AdminAccessTokenExpiredAt: now.Add(-time.Minute).UnixMilli()}
	if value.HasValidAdminToken(now) {
		t.Fatal("an expired token must not be valid")
	}
	value.AdminAccessTokenExpiredAt = now.Add(time.Minute).UnixMilli()
	if !value.HasValidAdminToken(now) {
		t.Fatal("a token that expires later must be valid")
	}
	value.ClearAdminToken()
	if value.HasValidAdminToken(now) {
		t.Fatal("a cleared token must not be valid")
	}
}

func TestNormalizeSiteURL(t *testing.T) {
	cases := map[string]string{
		"admin.example.com":            "https://admin.example.com",
		"https://admin.example.com/":   "https://admin.example.com",
		" http://localhost:9090 ":      "http://localhost:9090",
		"https://example.com/admin///": "https://example.com/admin",
	}
	for input, expected := range cases {
		actual, err := NormalizeSiteURL(input)
		if err != nil || actual != expected {
			t.Fatalf("%q: expected %q, got %q (%v)", input, expected, actual, err)
		}
	}
	for _, input := range []string{"", "ftp://example.com", "https://example.com/?a=1"} {
		if _, err := NormalizeSiteURL(input); err == nil {
			t.Fatalf("%q must be rejected", input)
		}
	}
}

func TestKeyRotationRequestIsTakenOnce(t *testing.T) {
	home := t.TempDir()
	if HasKeyRotationRequest(home) || TakeKeyRotationRequest(home) {
		t.Fatal("no request at first")
	}
	if err := RequestKeyRotation(home); err != nil {
		t.Fatal(err)
	}
	if !HasKeyRotationRequest(home) {
		t.Fatal("the request must be visible")
	}
	if !TakeKeyRotationRequest(home) || TakeKeyRotationRequest(home) {
		t.Fatal("the request must be taken exactly once")
	}
}

func TestRemovingAMissingPendingKeyIsNotAnError(t *testing.T) {
	if err := RemovePendingPrivateKey(t.TempDir()); err != nil {
		t.Fatal(err)
	}
}
