package wg

import (
	"strings"
	"testing"

	"vpn-client/internal/wgkey"
)

func key(b byte) wgkey.Key {
	var k wgkey.Key
	k[0] = b
	return k
}

func TestNewPeerIsAddedWithKeepaliveAndAllowedIps(t *testing.T) {
	uapi, next := buildPeersUAPI(map[wgkey.Key]Peer{}, []Peer{
		{PublicKey: key(1), Endpoint: "192.168.1.5:41641", AllowedIPs: []string{"100.64.0.5/32"}},
	})
	expected := "public_key=" + key(1).Hex() + "\n" +
		"endpoint=192.168.1.5:41641\n" +
		"persistent_keepalive_interval=25\n" +
		"replace_allowed_ips=true\n" +
		"allowed_ip=100.64.0.5/32\n"
	if uapi != expected {
		t.Fatalf("unexpected uapi:\n%s", uapi)
	}
	if len(next) != 1 {
		t.Fatalf("expected 1 peer, got %d", len(next))
	}
}

func TestUnchangedPeerIsNotSentAgain(t *testing.T) {
	peer := Peer{PublicKey: key(1), Endpoint: "1.2.3.4:5", AllowedIPs: []string{"100.64.0.5/32"}}
	_, current := buildPeersUAPI(map[wgkey.Key]Peer{}, []Peer{peer})
	uapi, _ := buildPeersUAPI(current, []Peer{peer})
	if uapi != "" {
		t.Fatalf("an unchanged peer must not reset its session, got:\n%s", uapi)
	}
}

func TestMissingPeerIsRemovedAndChangedPeerIsUpdatedInPlace(t *testing.T) {
	_, current := buildPeersUAPI(map[wgkey.Key]Peer{}, []Peer{
		{PublicKey: key(1), Endpoint: "1.2.3.4:5", AllowedIPs: []string{"100.64.0.5/32"}},
		{PublicKey: key(2), Endpoint: "1.2.3.4:6", AllowedIPs: []string{"100.64.0.6/32"}},
	})
	uapi, next := buildPeersUAPI(current, []Peer{
		{PublicKey: key(2), Endpoint: "5.6.7.8:6", AllowedIPs: []string{"100.64.0.6/32"}},
	})
	if !strings.Contains(uapi, "public_key="+key(1).Hex()+"\nremove=true\n") {
		t.Fatalf("peer 1 must be removed:\n%s", uapi)
	}
	if !strings.Contains(uapi, "public_key="+key(2).Hex()+"\nupdate_only=true\nendpoint=5.6.7.8:6\n") {
		t.Fatalf("peer 2 must be updated in place with its new endpoint:\n%s", uapi)
	}
	if _, found := next[key(1)]; found || len(next) != 1 {
		t.Fatalf("unexpected next peers %v", next)
	}
}

func TestSameEndpointIsNotResentWhenOnlyAllowedIpsChange(t *testing.T) {
	_, current := buildPeersUAPI(map[wgkey.Key]Peer{}, []Peer{
		{PublicKey: key(1), Endpoint: "1.2.3.4:5", AllowedIPs: []string{"100.64.0.5/32"}},
	})
	uapi, _ := buildPeersUAPI(current, []Peer{
		{PublicKey: key(1), Endpoint: "1.2.3.4:5", AllowedIPs: []string{"100.64.0.5/32", "fd00::5/128"}},
	})
	if strings.Contains(uapi, "endpoint=") {
		t.Fatalf("the endpoint learned by roaming must not be overwritten:\n%s", uapi)
	}
}
