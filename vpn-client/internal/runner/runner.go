package runner

import (
	"context"
	"errors"
	"fmt"
	"log"
	"net"
	"time"

	"vpn-client/internal/api"
	"vpn-client/internal/netinfo"
	"vpn-client/internal/wg"
	"vpn-client/internal/wgkey"
)

const (
	statusActive       = "ACTIVE"
	minPollInterval    = 5 * time.Second
	maxLocalEndpoints  = 8
	unknownPeerVersion = int64(-1)
)

var (
	ErrDeviceRevoked  = errors.New("the site no longer accepts this device (revoked, or its token expired)")
	ErrDeviceDisabled = errors.New("the device is disabled by an admin")
)

type AgentAPI interface {
	Heartbeat(ctx context.Context, deviceToken string, request api.HeartbeatRequest) (*api.HeartbeatResponse, error)
	Peers(ctx context.Context, deviceToken string, knownVersion int64) (*api.PeersResponse, error)
}

type PeerApplier interface {
	ApplyPeers(peers []wg.Peer) error
}

type Options struct {
	DeviceToken     string
	ListenPort      int
	PollInterval    time.Duration
	TunnelInterface string
	Network         *net.IPNet
	LocalNetworks   func(excludeInterface string, excludeNetwork *net.IPNet) ([]netinfo.LocalNetwork, error)
	OnStatusChanged func(status string)
	Logger          *log.Logger
}

type Runner struct {
	api          AgentAPI
	tunnel       PeerApplier
	options      Options
	knownVersion int64
	status       string
}

func New(agentAPI AgentAPI, tunnel PeerApplier, options Options) *Runner {
	if options.PollInterval < minPollInterval {
		options.PollInterval = minPollInterval
	}
	if options.LocalNetworks == nil {
		options.LocalNetworks = netinfo.LocalIPv4Networks
	}
	if options.Logger == nil {
		options.Logger = log.Default()
	}
	return &Runner{
		api:          agentAPI,
		tunnel:       tunnel,
		options:      options,
		knownVersion: unknownPeerVersion,
	}
}

func (r *Runner) Run(ctx context.Context) error {
	ticker := time.NewTicker(r.options.PollInterval)
	defer ticker.Stop()
	for {
		if err := r.Sync(ctx); err != nil {
			if errors.Is(err, ErrDeviceRevoked) || errors.Is(err, ErrDeviceDisabled) {
				r.tunnel.ApplyPeers(nil)
				return err
			}
			r.options.Logger.Printf("sync failed, retry in %s: %v", r.options.PollInterval, err)
		}
		select {
		case <-ctx.Done():
			return nil
		case <-ticker.C:
		}
	}
}

func (r *Runner) Sync(ctx context.Context) error {
	localNetworks, err := r.options.LocalNetworks(r.options.TunnelInterface, r.options.Network)
	if err != nil {
		r.options.Logger.Printf("can not read the local addresses: %v", err)
	}
	if len(localNetworks) > maxLocalEndpoints {
		localNetworks = localNetworks[:maxLocalEndpoints]
	}
	heartbeat, err := r.api.Heartbeat(ctx, r.options.DeviceToken, api.HeartbeatRequest{
		Endpoints: localEndpoints(localNetworks, r.options.ListenPort),
	})
	if err != nil {
		return toRunnerError(err)
	}
	r.updateStatus(heartbeat.Status)
	if heartbeat.Status != statusActive {
		if r.knownVersion != unknownPeerVersion {
			if err := r.tunnel.ApplyPeers(nil); err != nil {
				return err
			}
			r.knownVersion = unknownPeerVersion
		}
		return nil
	}
	if heartbeat.Version == r.knownVersion {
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
	peers := toTunnelPeers(answer.Peers, localNetworks, r.options.Logger)
	if err := r.tunnel.ApplyPeers(peers); err != nil {
		return fmt.Errorf("can not apply the peers: %w", err)
	}
	r.knownVersion = answer.Version
	r.options.Logger.Printf("applied %d peers (version %d)", len(peers), answer.Version)
	return nil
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

func toTunnelPeers(peers []api.Peer, localNetworks []netinfo.LocalNetwork, logger *log.Logger) []wg.Peer {
	answer := make([]wg.Peer, 0, len(peers))
	for _, peer := range peers {
		publicKey, err := wgkey.ParseKey(peer.PublicKey)
		if err != nil {
			logger.Printf("skip peer %d (%s): %v", peer.DeviceID, peer.Name, err)
			continue
		}
		allowed := make([]string, 0, len(peer.AllowedIps))
		for _, value := range peer.AllowedIps {
			if _, _, err := net.ParseCIDR(value); err == nil {
				allowed = append(allowed, value)
			}
		}
		if len(allowed) == 0 {
			logger.Printf("skip peer %d (%s): no allowed IPs", peer.DeviceID, peer.Name)
			continue
		}
		answer = append(answer, wg.Peer{
			PublicKey:  publicKey,
			Endpoint:   chooseEndpoint(peer.Endpoints, localNetworks),
			AllowedIPs: allowed,
		})
	}
	return answer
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
