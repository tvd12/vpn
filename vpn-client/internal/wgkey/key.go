package wgkey

import (
	"crypto/ecdh"
	"crypto/rand"
	"encoding/base64"
	"encoding/hex"
	"errors"
	"strings"
)

const Size = 32

type Key [Size]byte

func GeneratePrivateKey() (Key, error) {
	var key Key
	if _, err := rand.Read(key[:]); err != nil {
		return key, err
	}
	key.clamp()
	return key, nil
}

func (k *Key) clamp() {
	k[0] &= 248
	k[31] = (k[31] & 127) | 64
}

func (k Key) PublicKey() (Key, error) {
	var public Key
	private, err := ecdh.X25519().NewPrivateKey(k[:])
	if err != nil {
		return public, err
	}
	copy(public[:], private.PublicKey().Bytes())
	return public, nil
}

func (k Key) IsZero() bool {
	return k == Key{}
}

func (k Key) String() string {
	return base64.StdEncoding.EncodeToString(k[:])
}

func (k Key) Hex() string {
	return hex.EncodeToString(k[:])
}

func ParseHex(value string) (Key, error) {
	var key Key
	decoded, err := hex.DecodeString(strings.TrimSpace(value))
	if err != nil || len(decoded) != Size {
		return key, errors.New("the key must be 64 hex characters")
	}
	copy(key[:], decoded)
	return key, nil
}

func ParseKey(value string) (Key, error) {
	var key Key
	decoded, err := base64.StdEncoding.DecodeString(strings.TrimSpace(value))
	if err != nil {
		return key, errors.New("the key is not valid base64")
	}
	if len(decoded) != Size {
		return key, errors.New("the key must be 32 bytes")
	}
	copy(key[:], decoded)
	return key, nil
}
