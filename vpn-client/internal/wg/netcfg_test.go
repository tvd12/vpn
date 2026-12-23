package wg

import "testing"

func TestParseNetworkRejectsAddressOutsideNetwork(t *testing.T) {
	if _, _, err := parseNetwork("100.64.0.7", "100.64.0.0/10"); err != nil {
		t.Fatal(err)
	}
	if _, _, err := parseNetwork("192.168.1.7", "100.64.0.0/10"); err == nil {
		t.Fatal("an address outside the network must be rejected")
	}
	if _, _, err := parseNetwork("fd00::1", "100.64.0.0/10"); err == nil {
		t.Fatal("an IPv6 address must be rejected for the IPv4 network")
	}
}
