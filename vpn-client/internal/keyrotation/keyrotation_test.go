package keyrotation

import (
	"context"
	"errors"
	"testing"

	"vpn-client/internal/api"
	"vpn-client/internal/config"
	"vpn-client/internal/wgkey"
)

type fakeAPI struct {
	updateErr  error
	publicKeys []string
	sitePublic string
	tokens     []string
}

func (f *fakeAPI) UpdateKey(_ context.Context, deviceToken, publicKey string) error {
	f.tokens = append(f.tokens, deviceToken)
	if f.updateErr != nil {
		return f.updateErr
	}
	f.publicKeys = append(f.publicKeys, publicKey)
	f.sitePublic = publicKey
	return nil
}

func (f *fakeAPI) Me(context.Context, string) (*api.DeviceResponse, error) {
	return &api.DeviceResponse{ID: 1, PublicKey: f.sitePublic}, nil
}

func newHome(t *testing.T) (string, wgkey.Key) {
	home := t.TempDir()
	key, err := wgkey.GeneratePrivateKey()
	if err != nil {
		t.Fatal(err)
	}
	if err := config.SavePrivateKey(home, key); err != nil {
		t.Fatal(err)
	}
	return home, key
}

func TestRotateReplacesTheKeyOnlyAfterTheSiteAcceptsIt(t *testing.T) {
	home, oldKey := newHome(t)
	client := &fakeAPI{}
	newKey, err := Rotate(context.Background(), home, client, "vpnd_a")
	if err != nil {
		t.Fatal(err)
	}
	if newKey == oldKey {
		t.Fatal("a new key must be generated")
	}
	newPublic, _ := newKey.PublicKey()
	if len(client.publicKeys) != 1 || client.publicKeys[0] != newPublic.String() || client.tokens[0] != "vpnd_a" {
		t.Fatalf("the site must receive the new public key with the device token, got %v %v", client.publicKeys, client.tokens)
	}
	saved, _, _ := config.LoadPrivateKey(home)
	if saved != newKey {
		t.Fatal("private.key must hold the new key")
	}
	if _, found, _ := config.LoadPendingPrivateKey(home); found {
		t.Fatal("the pending key must be gone")
	}
}

func TestRotateKeepsTheOldKeyWhenTheSiteRefuses(t *testing.T) {
	home, oldKey := newHome(t)
	_, err := Rotate(context.Background(), home, &fakeAPI{updateErr: errors.New("publicKey: duplicated")}, "vpnd_a")
	if err == nil {
		t.Fatal("the error must be returned")
	}
	saved, _, _ := config.LoadPrivateKey(home)
	if saved != oldKey {
		t.Fatal("the old key must stay when the site refuses the new one")
	}
	if _, found, _ := config.LoadPendingPrivateKey(home); found {
		t.Fatal("a refused key must not stay pending")
	}
}

func TestRecoverPromotesThePendingKeyTheSiteAlreadyHas(t *testing.T) {
	home, _ := newHome(t)
	pending, _ := wgkey.GeneratePrivateKey()
	pendingPublic, _ := pending.PublicKey()
	config.SavePendingPrivateKey(home, pending)
	promoted, err := Recover(context.Background(), home, &fakeAPI{sitePublic: pendingPublic.String()}, "vpnd_a")
	if err != nil || !promoted {
		t.Fatalf("the pending key must be promoted, got %v %v", promoted, err)
	}
	saved, _, _ := config.LoadPrivateKey(home)
	if saved != pending {
		t.Fatal("private.key must hold the key the site knows")
	}
}

func TestRecoverDropsAPendingKeyTheSiteNeverGot(t *testing.T) {
	home, oldKey := newHome(t)
	oldPublic, _ := oldKey.PublicKey()
	pending, _ := wgkey.GeneratePrivateKey()
	config.SavePendingPrivateKey(home, pending)
	promoted, err := Recover(context.Background(), home, &fakeAPI{sitePublic: oldPublic.String()}, "vpnd_a")
	if err != nil || promoted {
		t.Fatalf("the pending key must be dropped, got %v %v", promoted, err)
	}
	saved, _, _ := config.LoadPrivateKey(home)
	if saved != oldKey {
		t.Fatal("the old key must stay")
	}
	if _, found, _ := config.LoadPendingPrivateKey(home); found {
		t.Fatal("the pending key must be removed")
	}
}

func TestRecoverWithoutPendingKeyDoesNotCallTheSite(t *testing.T) {
	home, _ := newHome(t)
	promoted, err := Recover(context.Background(), home, nil, "vpnd_a")
	if err != nil || promoted {
		t.Fatalf("nothing to recover, got %v %v", promoted, err)
	}
}
