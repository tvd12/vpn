package wgkey

import "testing"

func TestGeneratePrivateKeyIsClamped(t *testing.T) {
	key, err := GeneratePrivateKey()
	if err != nil {
		t.Fatal(err)
	}
	if key[0]&7 != 0 {
		t.Fatalf("low 3 bits of the first byte must be cleared: %08b", key[0])
	}
	if key[31]&128 != 0 || key[31]&64 == 0 {
		t.Fatalf("last byte must have bit 7 cleared and bit 6 set: %08b", key[31])
	}
}

func TestPublicKeyMatchesRfc7748Vector(t *testing.T) {
	private, err := ParseKey("dwdtCnMYpX08FsFyUbJmRd9ML4frwJkqsXf7pR25LCo=")
	if err != nil {
		t.Fatal(err)
	}
	public, err := private.PublicKey()
	if err != nil {
		t.Fatal(err)
	}
	if public.String() != "hSDwCYkwp1R0i33ctD73Wg2/Og0mOBr066SpjqqbTmo=" {
		t.Fatalf("unexpected public key %s", public)
	}
}

func TestParseKeyRejectsWrongLength(t *testing.T) {
	if _, err := ParseKey("AAAA"); err == nil {
		t.Fatal("a 3 byte key must be rejected")
	}
	if _, err := ParseKey("not base64!"); err == nil {
		t.Fatal("invalid base64 must be rejected")
	}
}
