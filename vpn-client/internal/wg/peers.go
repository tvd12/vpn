package wg

import (
	"fmt"
	"sort"
	"strings"

	"vpn-client/internal/wgkey"
)

const KeepaliveSeconds = 25

type Peer struct {
	PublicKey  wgkey.Key
	Endpoint   string
	AllowedIPs []string
}

func (p Peer) equal(other Peer) bool {
	if p.PublicKey != other.PublicKey || p.Endpoint != other.Endpoint {
		return false
	}
	if len(p.AllowedIPs) != len(other.AllowedIPs) {
		return false
	}
	for i := range p.AllowedIPs {
		if p.AllowedIPs[i] != other.AllowedIPs[i] {
			return false
		}
	}
	return true
}

func normalizePeer(peer Peer) Peer {
	allowed := append([]string(nil), peer.AllowedIPs...)
	sort.Strings(allowed)
	peer.AllowedIPs = allowed
	return peer
}

func buildPeersUAPI(current map[wgkey.Key]Peer, desired []Peer) (string, map[wgkey.Key]Peer) {
	next := make(map[wgkey.Key]Peer, len(desired))
	for _, peer := range desired {
		next[peer.PublicKey] = normalizePeer(peer)
	}
	var builder strings.Builder
	removed := make([]wgkey.Key, 0)
	for key := range current {
		if _, found := next[key]; !found {
			removed = append(removed, key)
		}
	}
	sort.Slice(removed, func(i, j int) bool { return removed[i].Hex() < removed[j].Hex() })
	for _, key := range removed {
		fmt.Fprintf(&builder, "public_key=%s\nremove=true\n", key.Hex())
	}
	keys := make([]wgkey.Key, 0, len(next))
	for key := range next {
		keys = append(keys, key)
	}
	sort.Slice(keys, func(i, j int) bool { return keys[i].Hex() < keys[j].Hex() })
	for _, key := range keys {
		peer := next[key]
		old, exists := current[key]
		if exists && old.equal(peer) {
			continue
		}
		fmt.Fprintf(&builder, "public_key=%s\n", key.Hex())
		if exists {
			builder.WriteString("update_only=true\n")
		}
		if peer.Endpoint != "" && (!exists || old.Endpoint != peer.Endpoint) {
			fmt.Fprintf(&builder, "endpoint=%s\n", peer.Endpoint)
		}
		fmt.Fprintf(&builder, "persistent_keepalive_interval=%d\n", KeepaliveSeconds)
		builder.WriteString("replace_allowed_ips=true\n")
		for _, allowed := range peer.AllowedIPs {
			fmt.Fprintf(&builder, "allowed_ip=%s\n", allowed)
		}
	}
	return builder.String(), next
}
