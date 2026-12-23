package netinfo

import (
	"net"
	"testing"
)

func cidr(value string) *net.IPNet {
	ip, network, _ := net.ParseCIDR(value)
	network.IP = ip
	return network
}

func TestCandidateKeepsLanAddressWithItsNetwork(t *testing.T) {
	candidate, ok := toCandidate(cidr("192.168.1.20/24"), nil)
	if !ok || candidate.Address.String() != "192.168.1.20" || candidate.Network.String() != "192.168.1.0/24" {
		t.Fatalf("unexpected candidate %+v %v", candidate, ok)
	}
}

func TestCandidateSkipsLoopbackLinkLocalIpv6AndVpnAddresses(t *testing.T) {
	_, vpn, _ := net.ParseCIDR("100.64.0.0/10")
	for _, value := range []string{"127.0.0.1/8", "169.254.3.4/16", "fe80::1/64", "100.64.0.7/10"} {
		if _, ok := toCandidate(cidr(value), vpn); ok {
			t.Fatalf("%s must be skipped", value)
		}
	}
}
