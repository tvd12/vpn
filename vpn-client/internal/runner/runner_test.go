package runner

import (
	"context"
	"errors"
	"io"
	"log"
	"net"
	"testing"

	"vpn-client/internal/api"
	"vpn-client/internal/netinfo"
	"vpn-client/internal/wg"
	"vpn-client/internal/wgkey"
)

type fakeAPI struct {
	status        string
	version       int64
	heartbeatErr  error
	peers         []api.Peer
	peersCalls    []int64
	lastHeartbeat api.HeartbeatRequest
}

func (f *fakeAPI) Heartbeat(_ context.Context, _ string, request api.HeartbeatRequest) (*api.HeartbeatResponse, error) {
	f.lastHeartbeat = request
	if f.heartbeatErr != nil {
		return nil, f.heartbeatErr
	}
	return &api.HeartbeatResponse{Status: f.status, Version: f.version}, nil
}

func (f *fakeAPI) Peers(_ context.Context, _ string, knownVersion int64) (*api.PeersResponse, error) {
	f.peersCalls = append(f.peersCalls, knownVersion)
	if knownVersion == f.version {
		return &api.PeersResponse{Version: f.version, Changed: false}, nil
	}
	return &api.PeersResponse{Version: f.version, Changed: true, Peers: f.peers}, nil
}

type fakeTunnel struct {
	applied [][]wg.Peer
}

func (f *fakeTunnel) ApplyPeers(peers []wg.Peer) error {
	f.applied = append(f.applied, peers)
	return nil
}

func lan(value string) netinfo.LocalNetwork {
	ip, network, _ := net.ParseCIDR(value)
	return netinfo.LocalNetwork{Address: ip.To4(), Network: network}
}

func newTestRunner(agentAPI AgentAPI, tunnel PeerApplier) *Runner {
	return New(agentAPI, tunnel, Options{
		DeviceToken: "vpnd_x",
		ListenPort:  41641,
		LocalNetworks: func(string, *net.IPNet) ([]netinfo.LocalNetwork, error) {
			return []netinfo.LocalNetwork{lan("192.168.1.20/24")}, nil
		},
		Logger: log.New(io.Discard, "", 0),
	})
}

func peer(id int64, endpoints ...api.Endpoint) api.Peer {
	var k wgkey.Key
	k[0] = byte(id)
	return api.Peer{
		DeviceID:   id,
		PublicKey:  k.String(),
		AllowedIps: []string{"100.64.0." + string(rune('0'+id)) + "/32"},
		Endpoints:  endpoints,
	}
}

func TestPeersAreFetchedOnlyWhenTheVersionChanges(t *testing.T) {
	agentAPI := &fakeAPI{status: "ACTIVE", version: 3, peers: []api.Peer{peer(5)}}
	tunnel := &fakeTunnel{}
	r := newTestRunner(agentAPI, tunnel)
	for i := 0; i < 3; i++ {
		if err := r.Sync(context.Background()); err != nil {
			t.Fatal(err)
		}
	}
	if len(agentAPI.peersCalls) != 1 || agentAPI.peersCalls[0] != -1 {
		t.Fatalf("peers must be fetched once for an unchanged version, calls: %v", agentAPI.peersCalls)
	}
	if len(tunnel.applied) != 1 || len(tunnel.applied[0]) != 1 {
		t.Fatalf("expected one apply with one peer, got %v", tunnel.applied)
	}
	agentAPI.version = 4
	agentAPI.peers = nil
	if err := r.Sync(context.Background()); err != nil {
		t.Fatal(err)
	}
	if agentAPI.peersCalls[1] != 3 || len(tunnel.applied) != 2 || len(tunnel.applied[1]) != 0 {
		t.Fatalf("the new version must replace the peers, calls %v applied %v", agentAPI.peersCalls, tunnel.applied)
	}
}

func TestHeartbeatReportsLanAddressesWithListenPort(t *testing.T) {
	agentAPI := &fakeAPI{status: "PENDING"}
	r := newTestRunner(agentAPI, &fakeTunnel{})
	if err := r.Sync(context.Background()); err != nil {
		t.Fatal(err)
	}
	endpoints := agentAPI.lastHeartbeat.Endpoints
	if len(endpoints) != 1 || endpoints[0].Address != "192.168.1.20" || endpoints[0].Port != 41641 || endpoints[0].EndpointType != "LOCAL" {
		t.Fatalf("unexpected endpoints %+v", endpoints)
	}
}

func TestPendingDeviceGetsNoPeersUntilApproved(t *testing.T) {
	agentAPI := &fakeAPI{status: "PENDING", version: 2, peers: []api.Peer{peer(5)}}
	tunnel := &fakeTunnel{}
	var statuses []string
	r := newTestRunner(agentAPI, tunnel)
	r.options.OnStatusChanged = func(status string) { statuses = append(statuses, status) }
	r.Sync(context.Background())
	if len(agentAPI.peersCalls) != 0 || len(tunnel.applied) != 0 {
		t.Fatal("a pending device must not fetch or apply peers")
	}
	agentAPI.status = "ACTIVE"
	r.Sync(context.Background())
	if len(tunnel.applied) != 1 {
		t.Fatal("peers must be applied once the device is approved")
	}
	if len(statuses) != 2 || statuses[0] != "PENDING" || statuses[1] != "ACTIVE" {
		t.Fatalf("status changes must be reported, got %v", statuses)
	}
}

func TestDeviceThatLeavesActiveDropsItsPeers(t *testing.T) {
	agentAPI := &fakeAPI{status: "ACTIVE", version: 2, peers: []api.Peer{peer(5)}}
	tunnel := &fakeTunnel{}
	r := newTestRunner(agentAPI, tunnel)
	r.Sync(context.Background())
	agentAPI.status = "PENDING"
	r.Sync(context.Background())
	if len(tunnel.applied) != 2 || tunnel.applied[1] != nil {
		t.Fatalf("peers must be removed, applied %v", tunnel.applied)
	}
	agentAPI.status = "ACTIVE"
	r.Sync(context.Background())
	if len(tunnel.applied) != 3 || len(tunnel.applied[2]) != 1 {
		t.Fatalf("peers must come back after re-activation even with the same version, applied %v", tunnel.applied)
	}
}

func TestRevokedDeviceStopsAndRemovesPeers(t *testing.T) {
	agentAPI := &fakeAPI{heartbeatErr: &api.Error{Status: 401}}
	tunnel := &fakeTunnel{}
	err := newTestRunner(agentAPI, tunnel).Run(context.Background())
	if !errors.Is(err, ErrDeviceRevoked) {
		t.Fatalf("expected ErrDeviceRevoked, got %v", err)
	}
	if len(tunnel.applied) != 1 || tunnel.applied[0] != nil {
		t.Fatalf("peers must be removed on revoke, applied %v", tunnel.applied)
	}
	agentAPI.heartbeatErr = &api.Error{Status: 403}
	if err := newTestRunner(agentAPI, &fakeTunnel{}).Sync(context.Background()); !errors.Is(err, ErrDeviceDisabled) {
		t.Fatalf("expected ErrDeviceDisabled, got %v", err)
	}
}

func TestPeerWithInvalidKeyIsSkipped(t *testing.T) {
	bad := peer(6)
	bad.PublicKey = "not-a-key"
	agentAPI := &fakeAPI{status: "ACTIVE", version: 1, peers: []api.Peer{peer(5), bad}}
	tunnel := &fakeTunnel{}
	newTestRunner(agentAPI, tunnel).Sync(context.Background())
	if len(tunnel.applied) != 1 || len(tunnel.applied[0]) != 1 {
		t.Fatalf("only the valid peer must be applied, got %v", tunnel.applied)
	}
}

func TestEndpointPrefersSameLanThenStun(t *testing.T) {
	local := []netinfo.LocalNetwork{lan("192.168.1.20/24")}
	sameLan := api.Endpoint{EndpointType: "LOCAL", Address: "192.168.1.30", Port: 41641}
	otherLan := api.Endpoint{EndpointType: "LOCAL", Address: "10.0.0.5", Port: 41641}
	stun := api.Endpoint{EndpointType: "STUN", Address: "203.0.113.9", Port: 60001}
	if got := chooseEndpoint([]api.Endpoint{stun, sameLan}, local); got != "192.168.1.30:41641" {
		t.Fatalf("same LAN must win, got %s", got)
	}
	if got := chooseEndpoint([]api.Endpoint{otherLan, stun}, local); got != "203.0.113.9:60001" {
		t.Fatalf("STUN must win over another LAN, got %s", got)
	}
	if got := chooseEndpoint([]api.Endpoint{otherLan}, local); got != "10.0.0.5:41641" {
		t.Fatalf("a LAN address is the last resort, got %s", got)
	}
	if got := chooseEndpoint(nil, local); got != "" {
		t.Fatalf("no endpoint means wait for the peer, got %s", got)
	}
	ipv6 := api.Endpoint{EndpointType: "STUN", Address: "2001:db8::1", Port: 51820}
	if got := chooseEndpoint([]api.Endpoint{ipv6}, local); got != "[2001:db8::1]:51820" {
		t.Fatalf("IPv6 endpoints need brackets, got %s", got)
	}
}
