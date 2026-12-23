package filter

import (
	"encoding/binary"
	"net/netip"
	"sync"
	"time"
)

const (
	protocolICMP      = 1
	protocolTCP       = 6
	protocolUDP       = 17
	icmpEchoReply     = 0
	icmpEchoRequest   = 8
	tcpFlowTimeout    = 2 * time.Hour
	udpFlowTimeout    = 3 * time.Minute
	icmpFlowTimeout   = 30 * time.Second
	maxFlows          = 65536
	sweepEveryInserts = 4096
)

type flowKey struct {
	protocol   uint8
	localPort  uint16
	remote     [4]byte
	remotePort uint16
}

type Filter struct {
	mutex   sync.Mutex
	rules   map[[4]byte]PortSet
	flows   map[flowKey]time.Time
	inserts int
	now     func() time.Time
}

func New() *Filter {
	return &Filter{
		rules: map[[4]byte]PortSet{},
		flows: map[flowKey]time.Time{},
		now:   time.Now,
	}
}

func (f *Filter) SetInboundRules(rules map[string][]string) {
	next := make(map[[4]byte]PortSet, len(rules))
	for address, ports := range rules {
		ip, err := netip.ParseAddr(address)
		if err != nil || !ip.Is4() {
			continue
		}
		next[ip.As4()] = ParsePorts(ports)
	}
	f.mutex.Lock()
	f.rules = next
	f.mutex.Unlock()
}

func (f *Filter) TrackOutbound(packet []byte) {
	header, ok := parseIPv4(packet)
	if !ok || header.fragmentOffset != 0 {
		return
	}
	key, timeout, ok := outboundFlow(header)
	if !ok {
		return
	}
	f.mutex.Lock()
	defer f.mutex.Unlock()
	f.flows[key] = f.now().Add(timeout)
	f.inserts++
	if f.inserts >= sweepEveryInserts || len(f.flows) > maxFlows {
		f.sweep()
	}
}

func (f *Filter) AllowInbound(packet []byte) bool {
	header, ok := parseIPv4(packet)
	if !ok {
		return false
	}
	f.mutex.Lock()
	defer f.mutex.Unlock()
	ports, known := f.rules[header.source]
	if !known {
		return false
	}
	if ports.all {
		return true
	}
	if header.fragmentOffset != 0 {
		return false
	}
	key, ok := inboundFlow(header)
	if ok {
		if expiredAt, found := f.flows[key]; found && f.now().Before(expiredAt) {
			return true
		}
	}
	switch header.protocol {
	case protocolTCP, protocolUDP:
		return header.hasPorts && ports.Contains(header.destinationPort)
	case protocolICMP:
		return header.icmpType == icmpEchoRequest && !ports.IsEmpty()
	}
	return false
}

func (f *Filter) sweep() {
	now := f.now()
	for key, expiredAt := range f.flows {
		if !now.Before(expiredAt) {
			delete(f.flows, key)
		}
	}
	f.inserts = 0
	if len(f.flows) > maxFlows {
		f.flows = map[flowKey]time.Time{}
	}
}

type ipv4Header struct {
	protocol        uint8
	source          [4]byte
	destination     [4]byte
	fragmentOffset  uint16
	hasPorts        bool
	sourcePort      uint16
	destinationPort uint16
	icmpType        uint8
	icmpID          uint16
}

func parseIPv4(packet []byte) (ipv4Header, bool) {
	var header ipv4Header
	if len(packet) < 20 || packet[0]>>4 != 4 {
		return header, false
	}
	headerLength := int(packet[0]&0x0f) * 4
	if headerLength < 20 || len(packet) < headerLength {
		return header, false
	}
	header.protocol = packet[9]
	copy(header.source[:], packet[12:16])
	copy(header.destination[:], packet[16:20])
	header.fragmentOffset = binary.BigEndian.Uint16(packet[6:8]) & 0x1fff
	payload := packet[headerLength:]
	if header.fragmentOffset != 0 {
		return header, true
	}
	switch header.protocol {
	case protocolTCP, protocolUDP:
		if len(payload) >= 4 {
			header.hasPorts = true
			header.sourcePort = binary.BigEndian.Uint16(payload[0:2])
			header.destinationPort = binary.BigEndian.Uint16(payload[2:4])
		}
	case protocolICMP:
		if len(payload) >= 8 {
			header.icmpType = payload[0]
			header.icmpID = binary.BigEndian.Uint16(payload[4:6])
		}
	}
	return header, true
}

func outboundFlow(header ipv4Header) (flowKey, time.Duration, bool) {
	switch header.protocol {
	case protocolTCP, protocolUDP:
		if !header.hasPorts {
			return flowKey{}, 0, false
		}
		timeout := udpFlowTimeout
		if header.protocol == protocolTCP {
			timeout = tcpFlowTimeout
		}
		return flowKey{
			protocol:   header.protocol,
			localPort:  header.sourcePort,
			remote:     header.destination,
			remotePort: header.destinationPort,
		}, timeout, true
	case protocolICMP:
		if header.icmpType != icmpEchoRequest {
			return flowKey{}, 0, false
		}
		return flowKey{protocol: protocolICMP, localPort: header.icmpID, remote: header.destination}, icmpFlowTimeout, true
	}
	return flowKey{}, 0, false
}

func inboundFlow(header ipv4Header) (flowKey, bool) {
	switch header.protocol {
	case protocolTCP, protocolUDP:
		if !header.hasPorts {
			return flowKey{}, false
		}
		return flowKey{
			protocol:   header.protocol,
			localPort:  header.destinationPort,
			remote:     header.source,
			remotePort: header.sourcePort,
		}, true
	case protocolICMP:
		if header.icmpType != icmpEchoReply {
			return flowKey{}, false
		}
		return flowKey{protocol: protocolICMP, localPort: header.icmpID, remote: header.source}, true
	}
	return flowKey{}, false
}
