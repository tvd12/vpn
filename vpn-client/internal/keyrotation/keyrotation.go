package keyrotation

import (
	"context"
	"fmt"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
	"vpn-client/internal/wgkey"
)

type KeyAPI interface {
	UpdateKey(ctx context.Context, deviceToken, publicKey string) error
}

type DeviceAPI interface {
	Me(ctx context.Context, deviceToken string) (*api.DeviceResponse, error)
}

func Rotate(ctx context.Context, home string, client KeyAPI, deviceToken string) (wgkey.Key, error) {
	privateKey, err := wgkey.GeneratePrivateKey()
	if err != nil {
		return wgkey.Key{}, err
	}
	publicKey, err := privateKey.PublicKey()
	if err != nil {
		return wgkey.Key{}, err
	}
	if err := config.SavePendingPrivateKey(home, privateKey); err != nil {
		return wgkey.Key{}, err
	}
	if err := client.UpdateKey(ctx, deviceToken, publicKey.String()); err != nil {
		config.RemovePendingPrivateKey(home)
		return wgkey.Key{}, err
	}
	if err := config.PromotePendingPrivateKey(home); err != nil {
		return privateKey, fmt.Errorf("the site has the new key but the key file could not be replaced, the next start finishes it: %w", err)
	}
	return privateKey, nil
}

func Recover(ctx context.Context, home string, client DeviceAPI, deviceToken string) (bool, error) {
	pending, found, err := config.LoadPendingPrivateKey(home)
	if err != nil || !found {
		if err != nil {
			config.RemovePendingPrivateKey(home)
		}
		return false, err
	}
	publicKey, err := pending.PublicKey()
	if err != nil {
		return false, err
	}
	device, err := client.Me(ctx, deviceToken)
	if err != nil {
		return false, err
	}
	if device.PublicKey == publicKey.String() {
		return true, config.PromotePendingPrivateKey(home)
	}
	return false, config.RemovePendingPrivateKey(home)
}
