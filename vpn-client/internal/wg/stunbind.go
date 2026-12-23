package wg

import (
	"context"
	"errors"
	"fmt"
	"net"
	"net/netip"
	"sync"
	"time"

	"golang.zx2c4.com/wireguard/conn"

	"vpn-client/internal/stun"
)

const stunRequestTimeout = 2 * time.Second

type stunBind struct {
	conn.Bind
	mutex   sync.Mutex
	pending map[stun.TransactionID]chan netip.AddrPort
}

func newStunBind(inner conn.Bind) *stunBind {
	return &stunBind{
		Bind:    inner,
		pending: map[stun.TransactionID]chan netip.AddrPort{},
	}
}

func (b *stunBind) Open(port uint16) ([]conn.ReceiveFunc, uint16, error) {
	functions, actualPort, err := b.Bind.Open(port)
	if err != nil {
		return nil, 0, err
	}
	wrapped := make([]conn.ReceiveFunc, 0, len(functions))
	for _, function := range functions {
		wrapped = append(wrapped, b.wrapReceive(function))
	}
	return wrapped, actualPort, nil
}

func (b *stunBind) wrapReceive(receive conn.ReceiveFunc) conn.ReceiveFunc {
	return func(packets [][]byte, sizes []int, endpoints []conn.Endpoint) (int, error) {
		for {
			count, err := receive(packets, sizes, endpoints)
			if err != nil {
				return count, err
			}
			kept := 0
			for i := 0; i < count; i++ {
				packet := packets[i][:sizes[i]]
				if stun.IsBindingSuccess(packet) && b.deliver(packet) {
					continue
				}
				if kept != i {
					copy(packets[kept], packet)
					sizes[kept] = sizes[i]
					endpoints[kept] = endpoints[i]
				}
				kept++
			}
			if kept > 0 || count == 0 {
				return kept, nil
			}
		}
	}
}

func (b *stunBind) deliver(packet []byte) bool {
	id := stun.TransactionOf(packet)
	b.mutex.Lock()
	channel, found := b.pending[id]
	if found {
		delete(b.pending, id)
	}
	b.mutex.Unlock()
	if !found {
		return false
	}
	address, err := stun.ParseBindingSuccess(packet)
	if err == nil {
		channel <- address
	}
	close(channel)
	return true
}

func (b *stunBind) discover(ctx context.Context, servers []string) (netip.AddrPort, error) {
	var lastErr error = errors.New("no STUN server")
	for _, server := range servers {
		address, err := b.ask(ctx, server)
		if err == nil {
			return address, nil
		}
		lastErr = fmt.Errorf("%s: %w", server, err)
		if ctx.Err() != nil {
			break
		}
	}
	return netip.AddrPort{}, lastErr
}

func (b *stunBind) ask(ctx context.Context, server string) (netip.AddrPort, error) {
	resolved, err := net.DefaultResolver.LookupNetIP(ctx, "ip4", hostOf(server))
	if err != nil || len(resolved) == 0 {
		return netip.AddrPort{}, fmt.Errorf("can not resolve: %w", err)
	}
	port, err := portOf(server)
	if err != nil {
		return netip.AddrPort{}, err
	}
	endpoint, err := b.Bind.ParseEndpoint(netip.AddrPortFrom(resolved[0], port).String())
	if err != nil {
		return netip.AddrPort{}, err
	}
	id, err := stun.NewTransactionID()
	if err != nil {
		return netip.AddrPort{}, err
	}
	answer := make(chan netip.AddrPort, 1)
	b.mutex.Lock()
	b.pending[id] = answer
	b.mutex.Unlock()
	defer func() {
		b.mutex.Lock()
		delete(b.pending, id)
		b.mutex.Unlock()
	}()
	if err := b.Bind.Send([][]byte{stun.BindingRequest(id)}, endpoint); err != nil {
		return netip.AddrPort{}, err
	}
	timer := time.NewTimer(stunRequestTimeout)
	defer timer.Stop()
	select {
	case address, ok := <-answer:
		if !ok {
			return netip.AddrPort{}, errors.New("invalid STUN response")
		}
		return address, nil
	case <-timer.C:
		return netip.AddrPort{}, errors.New("no STUN response")
	case <-ctx.Done():
		return netip.AddrPort{}, ctx.Err()
	}
}

func hostOf(server string) string {
	host, _, err := net.SplitHostPort(server)
	if err != nil {
		return server
	}
	return host
}

func portOf(server string) (uint16, error) {
	_, value, err := net.SplitHostPort(server)
	if err != nil {
		return 3478, nil
	}
	port, err := net.LookupPort("udp", value)
	if err != nil || port <= 0 || port > 65535 {
		return 0, fmt.Errorf("invalid STUN port %q", value)
	}
	return uint16(port), nil
}
