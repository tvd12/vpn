package config

import (
	"crypto/rand"
	"encoding/json"
	"errors"
	"fmt"
	"net/url"
	"os"
	"path/filepath"
	"runtime"
	"strings"
	"time"

	"vpn-client/internal/wgkey"
)

const (
	HomeEnv        = "VPN_CLIENT_HOME"
	configFileName = "config.json"
	keyFileName    = "private.key"

	pendingKeyFileName         = "private.key.new"
	keyRotationRequestFileName = "rotate-key.request"
)

type Device struct {
	ID                  int64    `json:"id"`
	NetworkID           int64    `json:"networkId,omitempty"`
	Name                string   `json:"name"`
	Status              string   `json:"status"`
	Ipv4Address         string   `json:"ipv4Address"`
	NetworkCidr         string   `json:"networkCidr"`
	Mtu                 int      `json:"mtu"`
	StunServers         []string `json:"stunServers,omitempty"`
	PollIntervalSeconds int      `json:"pollIntervalSeconds"`
	Token               string   `json:"token"`
	TokenIssuedAt       int64    `json:"tokenIssuedAt,omitempty"`
	TokenExpiredAt      int64    `json:"tokenExpiredAt"`
}

type Config struct {
	SiteURL                   string  `json:"siteUrl,omitempty"`
	LoginDeviceID             string  `json:"loginDeviceId,omitempty"`
	AdminAccessToken          string  `json:"adminAccessToken,omitempty"`
	AdminAccessTokenExpiredAt int64   `json:"adminAccessTokenExpiredAt,omitempty"`
	ListenPort                int     `json:"listenPort,omitempty"`
	Device                    *Device `json:"device,omitempty"`
}

func Home() (string, error) {
	if value := strings.TrimSpace(os.Getenv(HomeEnv)); value != "" {
		return filepath.Clean(value), nil
	}
	switch runtime.GOOS {
	case "darwin":
		return "/Library/Application Support/EzyPlatform VPN", nil
	case "windows":
		programData := os.Getenv("ProgramData")
		if programData == "" {
			return "", errors.New("ProgramData is not set, set " + HomeEnv)
		}
		return filepath.Join(programData, "EzyPlatform VPN"), nil
	}
	return "/etc/ezyplatform-vpn", nil
}

func Load(home string) (*Config, error) {
	data, err := os.ReadFile(filepath.Join(home, configFileName))
	if errors.Is(err, os.ErrNotExist) {
		return &Config{}, nil
	}
	if err != nil {
		return nil, permissionHint(err)
	}
	var value Config
	if err := json.Unmarshal(data, &value); err != nil {
		return nil, fmt.Errorf("%s is broken: %w", configFileName, err)
	}
	return &value, nil
}

func Save(home string, value *Config) error {
	data, err := json.MarshalIndent(value, "", "  ")
	if err != nil {
		return err
	}
	return writePrivateFile(home, configFileName, append(data, '\n'))
}

func LoadPrivateKey(home string) (wgkey.Key, bool, error) {
	return loadKeyFile(home, keyFileName)
}

func LoadPendingPrivateKey(home string) (wgkey.Key, bool, error) {
	return loadKeyFile(home, pendingKeyFileName)
}

func SavePendingPrivateKey(home string, key wgkey.Key) error {
	return writePrivateFile(home, pendingKeyFileName, []byte(key.String()+"\n"))
}

func PromotePendingPrivateKey(home string) error {
	return permissionHint(os.Rename(filepath.Join(home, pendingKeyFileName), filepath.Join(home, keyFileName)))
}

func RemovePendingPrivateKey(home string) error {
	return removeFile(filepath.Join(home, pendingKeyFileName))
}

func RequestKeyRotation(home string) error {
	return writePrivateFile(home, keyRotationRequestFileName, []byte("1\n"))
}

func HasKeyRotationRequest(home string) bool {
	_, err := os.Stat(filepath.Join(home, keyRotationRequestFileName))
	return err == nil
}

func TakeKeyRotationRequest(home string) bool {
	return os.Remove(filepath.Join(home, keyRotationRequestFileName)) == nil
}

func removeFile(file string) error {
	if err := os.Remove(file); err != nil && !errors.Is(err, os.ErrNotExist) {
		return permissionHint(err)
	}
	return nil
}

func loadKeyFile(home, name string) (wgkey.Key, bool, error) {
	data, err := os.ReadFile(filepath.Join(home, name))
	if errors.Is(err, os.ErrNotExist) {
		return wgkey.Key{}, false, nil
	}
	if err != nil {
		return wgkey.Key{}, false, permissionHint(err)
	}
	key, err := wgkey.ParseKey(string(data))
	if err != nil {
		return wgkey.Key{}, false, fmt.Errorf("%s is broken: %w", name, err)
	}
	return key, true, nil
}

func SavePrivateKey(home string, key wgkey.Key) error {
	return writePrivateFile(home, keyFileName, []byte(key.String()+"\n"))
}

func (c *Config) EnsureLoginDeviceID() bool {
	if c.LoginDeviceID != "" {
		return false
	}
	c.LoginDeviceID = newUUID()
	return true
}

func (c *Config) HasValidAdminToken(now time.Time) bool {
	if c.AdminAccessToken == "" {
		return false
	}
	return c.AdminAccessTokenExpiredAt <= 0 || now.Before(time.UnixMilli(c.AdminAccessTokenExpiredAt))
}

func (c *Config) ClearAdminToken() {
	c.AdminAccessToken = ""
	c.AdminAccessTokenExpiredAt = 0
}

func (c *Config) IsRegistered() bool {
	return c.Device != nil && c.Device.Token != ""
}

func NormalizeSiteURL(value string) (string, error) {
	value = strings.TrimSpace(value)
	if value == "" {
		return "", errors.New("the site URL is empty")
	}
	if !strings.Contains(value, "://") {
		value = "https://" + value
	}
	parsed, err := url.Parse(value)
	if err != nil || parsed.Host == "" || (parsed.Scheme != "https" && parsed.Scheme != "http") {
		return "", fmt.Errorf("invalid site URL: %q", value)
	}
	if parsed.RawQuery != "" || parsed.Fragment != "" {
		return "", fmt.Errorf("the site URL must not have a query or fragment: %q", value)
	}
	return strings.TrimRight(parsed.Scheme+"://"+parsed.Host+parsed.Path, "/"), nil
}

func writePrivateFile(home, name string, data []byte) error {
	if err := os.MkdirAll(home, 0o700); err != nil {
		return permissionHint(err)
	}
	file := filepath.Join(home, name)
	temp := file + ".tmp"
	if err := os.WriteFile(temp, data, 0o600); err != nil {
		return permissionHint(err)
	}
	if err := os.Chmod(temp, 0o600); err != nil {
		os.Remove(temp)
		return err
	}
	return os.Rename(temp, file)
}

func permissionHint(err error) error {
	if errors.Is(err, os.ErrPermission) {
		return fmt.Errorf("%w (run as root/administrator, or set %s to a folder you own)", err, HomeEnv)
	}
	return err
}

func newUUID() string {
	b := make([]byte, 16)
	if _, err := rand.Read(b); err != nil {
		panic(err)
	}
	b[6] = (b[6] & 0x0f) | 0x40
	b[8] = (b[8] & 0x3f) | 0x80
	return fmt.Sprintf("%x-%x-%x-%x-%x", b[0:4], b[4:6], b[6:8], b[8:10], b[10:])
}
