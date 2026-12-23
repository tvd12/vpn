package wg

import (
	"bufio"
	"context"
	"errors"
	"fmt"
	"net/netip"
	"strconv"
	"strings"
	"sync"
	"time"

	"golang.zx2c4.com/wireguard/conn"
	"golang.zx2c4.com/wireguard/device"
	"golang.zx2c4.com/wireguard/tun"

	"vpn-client/internal/filter"
	"vpn-client/internal/wgkey"
)

type Config struct {
	PrivateKey  wgkey.Key
	ListenPort  int
	Address     string
	NetworkCidr string
	Mtu         int
	Verbose     bool
}

type Tunnel struct {
	device *device.Device
	bind   *stunBind
	filter *filter.Filter
	name   string
	mutex  sync.Mutex
	peers  map[wgkey.Key]Peer
}

func Start(config Config) (*Tunnel, error) {
	if config.PrivateKey.IsZero() {
		return nil, errors.New("missing private key")
	}
	tunDevice, err := tun.CreateTUN(interfaceName(), config.Mtu)
	if err != nil {
		return nil, fmt.Errorf("can not create the TUN interface: %w", err)
	}
	name, err := tunDevice.Name()
	if err != nil {
		tunDevice.Close()
		return nil, err
	}
	level := device.LogLevelError
	if config.Verbose {
		level = device.LogLevelVerbose
	}
	packetFilter := filter.New()
	bind := newStunBind(conn.NewDefaultBind())
	wgDevice := device.NewDevice(
		&filteredTUN{Device: tunDevice, filter: packetFilter},
		bind,
		device.NewLogger(level, "wireguard: "),
	)
	tunnel := &Tunnel{
		device: wgDevice,
		bind:   bind,
		filter: packetFilter,
		name:   name,
		peers:  map[wgkey.Key]Peer{},
	}
	if err := tunnel.setPrivateKeyAndPort(config.PrivateKey, config.ListenPort); err != nil {
		wgDevice.Close()
		return nil, err
	}
	if err := configureInterface(name, config.Address, config.NetworkCidr, config.Mtu); err != nil {
		wgDevice.Close()
		return nil, fmt.Errorf("can not configure %s: %w", name, err)
	}
	if err := wgDevice.Up(); err != nil {
		wgDevice.Close()
		return nil, err
	}
	return tunnel, nil
}

func (t *Tunnel) setPrivateKeyAndPort(privateKey wgkey.Key, port int) error {
	err := t.device.IpcSet(fmt.Sprintf("private_key=%s\nlisten_port=%d\n", privateKey.Hex(), port))
	if err == nil || port == 0 {
		return err
	}
	return t.device.IpcSet(fmt.Sprintf("private_key=%s\nlisten_port=0\n", privateKey.Hex()))
}

func (t *Tunnel) SetPrivateKey(privateKey wgkey.Key) error {
	return t.device.IpcSet(fmt.Sprintf("private_key=%s\n", privateKey.Hex()))
}

func (t *Tunnel) Name() string {
	return t.name
}

func (t *Tunnel) ListenPort() (int, error) {
	state, err := t.device.IpcGet()
	if err != nil {
		return 0, err
	}
	scanner := bufio.NewScanner(strings.NewReader(state))
	for scanner.Scan() {
		line := scanner.Text()
		if strings.HasPrefix(line, "listen_port=") {
			return strconv.Atoi(strings.TrimPrefix(line, "listen_port="))
		}
	}
	return 0, errors.New("the listen port is unknown")
}

func (t *Tunnel) ApplyPeers(peers []Peer) error {
	t.mutex.Lock()
	defer t.mutex.Unlock()
	uapi, next := buildPeersUAPI(t.peers, peers)
	if uapi == "" {
		return nil
	}
	if err := t.device.IpcSet(uapi); err != nil {
		return err
	}
	t.peers = next
	return nil
}

func (t *Tunnel) SetInboundRules(rules map[string][]string) {
	t.filter.SetInboundRules(rules)
}

func (t *Tunnel) DiscoverPublicEndpoint(ctx context.Context, servers []string) (netip.AddrPort, error) {
	return t.bind.discover(ctx, servers)
}

func (t *Tunnel) LastHandshakes() (map[wgkey.Key]time.Time, error) {
	state, err := t.device.IpcGet()
	if err != nil {
		return nil, err
	}
	return parseHandshakes(state), nil
}

func (t *Tunnel) PeerCount() int {
	t.mutex.Lock()
	defer t.mutex.Unlock()
	return len(t.peers)
}

func (t *Tunnel) Close() {
	t.device.Close()
}
