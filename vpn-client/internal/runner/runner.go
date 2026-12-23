package runner

import (
	"context"
	"errors"
	"fmt"
	"log"
	"net"
	"net/netip"
	"slices"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/netinfo"
	"vpn-client/internal/wg"
	"vpn-client/internal/wgkey"
)

const (
	statusActive        = "ACTIVE"
	minPollInterval     = 5 * time.Second
	maxLocalEndpoints   = 8
	unknownPeerVersion  = int64(-1)
	stunTimeout         = 5 * time.Second
	staleHandshakeAfter = 3 * time.Minute
	endpointTryDuration = 20 * time.Second
	defaultRenewBefore  = 30 * 24 * time.Hour
	renewRetryInterval  = time.Hour
)

var (
	ErrDeviceRevoked  = errors.New("the site no longer accepts this device (revoked, or its token expired)")
	ErrDeviceDisabled = errors.New("the device is disabled by an admin")
)

type AgentAPI interface {
	Heartbeat(ctx context.Context, deviceToken string, request api.HeartbeatRequest) (*api.HeartbeatResponse, error)
	Peers(ctx context.Context, deviceToken string, knownVersion int64) (*api.PeersResponse, error)
	RenewToken(ctx context.Context, deviceToken string) (*api.TokenResponse, error)
}

type Tunnel interface {
	ApplyPeers(peers []wg.Peer) error
	SetInboundRules(rules map[string][]string)
	DiscoverPublicEndpoint(ctx context.Context, servers []string) (netip.AddrPort, error)
	LastHandshakes() (map[wgkey.Key]time.Time, error)
	SetPrivateKey(privateKey wgkey.Key) error
}

type Settings struct {
	Mtu          int
	StunServers  []string
	PollInterval time.Duration
}

type Options struct {
	DeviceToken       string
	TokenIssuedAt     time.Time
	TokenExpiredAt    time.Time
	Mtu               int
	RotateKey         func(ctx context.Context, deviceToken string) (wgkey.Key, error)
	OnTokenRenewed    func(token string, issuedAt, expiredAt time.Time)
	OnSettingsChanged func(settings Settings)
	ListenPort        int
	PollInterval      time.Duration
	StunServers       []string
	TunnelInterface   string
	Network           *net.IPNet
	LocalNetworks     func(excludeInterface string, excludeNetwork *net.IPNet) ([]netinfo.LocalNetwork, error)
	OnStatusChanged   func(status string)
	Now               func() time.Time
	Logger            *log.Logger
}

type endpointState struct {
	candidates []string
	index      int
	since      time.Time
}

type Runner struct {
	api            AgentAPI
	tunnel         Tunnel
	options        Options
	knownVersion   int64
	status         string
	peers          []api.Peer
	localNetworks  []netinfo.LocalNetwork
	endpoints      map[string]*endpointState
	publicEndpoint string
	stunError      string
	lastRenewTry   time.Time
}

func New(agentAPI AgentAPI, tunnel Tunnel, options Options) *Runner {
	if options.PollInterval < minPollInterval {
		options.PollInterval = minPollInterval
	}
	if options.LocalNetworks == nil {
		options.LocalNetworks = netinfo.LocalIPv4Networks
	}
	if options.Now == nil {
		options.Now = time.Now
	}
	if options.Logger == nil {
		options.Logger = log.Default()
	}
	return &Runner{
		api:          agentAPI,
		tunnel:       tunnel,
		options:      options,
		knownVersion: unknownPeerVersion,
		endpoints:    map[string]*endpointState{},
	}
}

func (r *Runner) Run(ctx context.Context) error {
	for {
		if err := r.Sync(ctx); err != nil {
			if errors.Is(err, ErrDeviceRevoked) || errors.Is(err, ErrDeviceDisabled) {
				r.dropPeers()
				return err
			}
			r.options.Logger.Printf("sync failed, retry in %s: %v", r.options.PollInterval, err)
		}
		timer := time.NewTimer(r.options.PollInterval)
		select {
		case <-ctx.Done():
			timer.Stop()
			return nil
		case <-timer.C:
		}
	}
}

func (r *Runner) Sync(ctx context.Context) error {
	r.rotateKeyIfRequested(ctx)
	localNetworks, err := r.options.LocalNetworks(r.options.TunnelInterface, r.options.Network)
	if err != nil {
		r.options.Logger.Printf("can not read the local addresses: %v", err)
	}
	if len(localNetworks) > maxLocalEndpoints {
		localNetworks = localNetworks[:maxLocalEndpoints]
	}
	r.localNetworks = localNetworks
	endpoints := localEndpoints(localNetworks, r.options.ListenPort)
	if public, ok := r.discoverPublicEndpoint(ctx); ok {
		endpoints = append(endpoints, public)
	}
	heartbeat, err := r.api.Heartbeat(ctx, r.options.DeviceToken, api.HeartbeatRequest{Endpoints: endpoints})
	if err != nil {
		return toRunnerError(err)
	}
	r.updateStatus(heartbeat.Status)
	r.applySettings(heartbeat)
	r.renewTokenIfNeeded(ctx, heartbeat.DeviceTokenExpiredAt)
	if heartbeat.Status != statusActive {
		if r.knownVersion != unknownPeerVersion {
			if err := r.dropPeers(); err != nil {
				return err
			}
		}
		return nil
	}
	if heartbeat.Version == r.knownVersion {
		if r.rotateStaleEndpoints() {
			return r.applyPeers()
		}
		return nil
	}
	answer, err := r.api.Peers(ctx, r.options.DeviceToken, r.knownVersion)
	if err != nil {
		return toRunnerError(err)
	}
	if !answer.Changed {
		r.knownVersion = answer.Version
		return nil
	}
	r.peers = answer.Peers
	r.refreshEndpointStates()
	if err := r.applyPeers(); err != nil {
		return err
	}
	r.knownVersion = answer.Version
	r.options.Logger.Printf("applied %d peers (version %d)", len(r.peers), answer.Version)
	return nil
}

func (r *Runner) rotateKeyIfRequested(ctx context.Context) {
	if r.options.RotateKey == nil {
		return
	}
	privateKey, err := r.options.RotateKey(ctx, r.options.DeviceToken)
	if !privateKey.IsZero() {
		if setErr := r.tunnel.SetPrivateKey(privateKey); setErr != nil {
			r.options.Logger.Printf("the site has the new key but the tunnel did not take it, restart vpn-client: %v", setErr)
		} else {
			r.options.Logger.Print("rotated the WireGuard key, peers reconnect with the new key")
		}
	}
	if err != nil {
		r.options.Logger.Printf("key rotation: %v", err)
	}
}

func (r *Runner) applySettings(heartbeat *api.HeartbeatResponse) {
	changed := false
	if heartbeat.PollIntervalSeconds > 0 {
		interval := max(time.Duration(heartbeat.PollIntervalSeconds)*time.Second, minPollInterval)
		if interval != r.options.PollInterval {
			r.options.Logger.Printf("poll interval changed to %s", interval)
			r.options.PollInterval = interval
			changed = true
		}
	}
	if len(heartbeat.StunServers) > 0 && !slices.Equal(heartbeat.StunServers, r.options.StunServers) {
		r.options.StunServers = slices.Clone(heartbeat.StunServers)
		changed = true
	}
	if heartbeat.Mtu > 0 && heartbeat.Mtu != r.options.Mtu {
		if r.options.Mtu > 0 {
			r.options.Logger.Printf("MTU changed to %d, it applies after vpn-client restarts", heartbeat.Mtu)
		}
		r.options.Mtu = heartbeat.Mtu
		changed = true
	}
	if changed && r.options.OnSettingsChanged != nil {
		r.options.OnSettingsChanged(Settings{
			Mtu:          r.options.Mtu,
			StunServers:  slices.Clone(r.options.StunServers),
			PollInterval: r.options.PollInterval,
		})
	}
}

func (r *Runner) renewTokenIfNeeded(ctx context.Context, expiredAtMillis int64) {
	if expiredAtMillis <= 0 {
		return
	}
	now := r.options.Now()
	if time.UnixMilli(expiredAtMillis).Sub(now) > r.renewBefore() {
		return
	}
	if !r.lastRenewTry.IsZero() && now.Sub(r.lastRenewTry) < renewRetryInterval {
		return
	}
	r.lastRenewTry = now
	answer, err := r.api.RenewToken(ctx, r.options.DeviceToken)
	if err != nil {
		r.options.Logger.Printf("can not renew the device token, retry in %s: %v", renewRetryInterval, err)
		return
	}
	r.options.DeviceToken = answer.DeviceToken
	r.options.TokenIssuedAt = now
	r.options.TokenExpiredAt = time.UnixMilli(answer.DeviceTokenExpiredAt)
	r.options.Logger.Printf("renewed the device token, valid until %s", r.options.TokenExpiredAt.Format(time.RFC3339))
	if r.options.OnTokenRenewed != nil {
		r.options.OnTokenRenewed(answer.DeviceToken, now, r.options.TokenExpiredAt)
	}
}

func (r *Runner) renewBefore() time.Duration {
	if r.options.TokenIssuedAt.IsZero() || !r.options.TokenExpiredAt.After(r.options.TokenIssuedAt) {
		return defaultRenewBefore
	}
	return r.options.TokenExpiredAt.Sub(r.options.TokenIssuedAt) / 3
}

func (r *Runner) discoverPublicEndpoint(ctx context.Context) (api.Endpoint, bool) {
	if len(r.options.StunServers) == 0 {
		return api.Endpoint{}, false
	}
	ctx, cancel := context.WithTimeout(ctx, stunTimeout)
	defer cancel()
	address, err := r.tunnel.DiscoverPublicEndpoint(ctx, r.options.StunServers)
	if err != nil {
		if r.stunError != err.Error() {
			r.options.Logger.Printf("STUN failed, peers outside the LAN may not reach this machine: %v", err)
		}
		r.stunError = err.Error()
		return api.Endpoint{}, false
	}
	r.stunError = ""
	value := address.String()
	if value != r.publicEndpoint {
		r.options.Logger.Printf("public endpoint: %s", value)
		r.publicEndpoint = value
	}
	return api.Endpoint{
		EndpointType: endpointTypeStun,
		Address:      address.Addr().Unmap().String(),
		Port:         int(address.Port()),
	}, true
}

func (r *Runner) refreshEndpointStates() {
	now := r.options.Now()
	next := make(map[string]*endpointState, len(r.peers))
	for _, peer := range r.peers {
		candidates := orderedEndpoints(peer.Endpoints, r.localNetworks)
		state, found := r.endpoints[peer.PublicKey]
		if !found || !sameStrings(state.candidates, candidates) {
			state = &endpointState{candidates: candidates, since: now}
		}
		next[peer.PublicKey] = state
	}
	r.endpoints = next
}

func (r *Runner) rotateStaleEndpoints() bool {
	handshakes, err := r.tunnel.LastHandshakes()
	if err != nil {
		return false
	}
	now := r.options.Now()
	rotated := false
	for _, peer := range r.peers {
		state := r.endpoints[peer.PublicKey]
		if state == nil || len(state.candidates) < 2 {
			continue
		}
		key, err := wgkey.ParseKey(peer.PublicKey)
		if err != nil {
			continue
		}
		last := handshakes[key]
		if !last.IsZero() && now.Sub(last) < staleHandshakeAfter {
			state.since = now
			continue
		}
		if now.Sub(state.since) < endpointTryDuration {
			continue
		}
		state.index = (state.index + 1) % len(state.candidates)
		state.since = now
		rotated = true
		r.options.Logger.Printf("no handshake with %s, trying %s", peer.Name, state.candidates[state.index])
	}
	return rotated
}

func (r *Runner) applyPeers() error {
	rules := make(map[string][]string, len(r.peers))
	peers := make([]wg.Peer, 0, len(r.peers))
	for _, peer := range r.peers {
		publicKey, err := wgkey.ParseKey(peer.PublicKey)
		if err != nil {
			r.options.Logger.Printf("skip peer %d (%s): %v", peer.DeviceID, peer.Name, err)
			continue
		}
		allowed := make([]string, 0, len(peer.AllowedIps))
		for _, value := range peer.AllowedIps {
			if _, _, err := net.ParseCIDR(value); err == nil {
				allowed = append(allowed, value)
			}
		}
		if len(allowed) == 0 {
			r.options.Logger.Printf("skip peer %d (%s): no allowed IPs", peer.DeviceID, peer.Name)
			continue
		}
		endpoint := ""
		if state := r.endpoints[peer.PublicKey]; state != nil && len(state.candidates) > 0 {
			endpoint = state.candidates[state.index]
		}
		peers = append(peers, wg.Peer{PublicKey: publicKey, Endpoint: endpoint, AllowedIPs: allowed})
		rules[peer.Ipv4Address] = peer.InboundPorts
	}
	r.tunnel.SetInboundRules(rules)
	if err := r.tunnel.ApplyPeers(peers); err != nil {
		return fmt.Errorf("can not apply the peers: %w", err)
	}
	return nil
}

func (r *Runner) dropPeers() error {
	r.peers = nil
	r.endpoints = map[string]*endpointState{}
	r.knownVersion = unknownPeerVersion
	r.tunnel.SetInboundRules(nil)
	return r.tunnel.ApplyPeers(nil)
}

func (r *Runner) updateStatus(status string) {
	if status == r.status {
		return
	}
	if r.status != "" || status != statusActive {
		r.options.Logger.Printf("device status: %s", status)
	}
	r.status = status
	if r.options.OnStatusChanged != nil {
		r.options.OnStatusChanged(status)
	}
}

func sameStrings(a, b []string) bool {
	if len(a) != len(b) {
		return false
	}
	for i := range a {
		if a[i] != b[i] {
			return false
		}
	}
	return true
}

func toRunnerError(err error) error {
	if api.IsUnauthorized(err) {
		return ErrDeviceRevoked
	}
	if api.IsForbidden(err) {
		return ErrDeviceDisabled
	}
	return err
}
