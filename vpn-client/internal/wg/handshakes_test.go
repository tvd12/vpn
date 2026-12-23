package wg

import (
	"testing"
)

func TestParseHandshakesPerPeer(t *testing.T) {
	state := "private_key=" + key(9).Hex() + "\nlisten_port=41641\n" +
		"public_key=" + key(1).Hex() + "\nendpoint=1.2.3.4:5\nlast_handshake_time_sec=1700000000\nlast_handshake_time_nsec=5\n" +
		"public_key=" + key(2).Hex() + "\nlast_handshake_time_sec=0\nlast_handshake_time_nsec=0\n"
	handshakes := parseHandshakes(state)
	if len(handshakes) != 2 {
		t.Fatalf("expected 2 peers, got %d", len(handshakes))
	}
	if handshakes[key(1)].Unix() != 1700000000 {
		t.Fatalf("unexpected handshake %v", handshakes[key(1)])
	}
	if !handshakes[key(2)].IsZero() {
		t.Fatal("a peer without handshake must have a zero time")
	}
}
