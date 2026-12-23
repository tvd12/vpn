package filter

import (
	"encoding/binary"
	"testing"
	"time"
)

var (
	self = [4]byte{100, 64, 0, 1}
	peer = [4]byte{100, 64, 0, 2}
)

func packet(protocol uint8, source, destination [4]byte, payload []byte) []byte {
	data := make([]byte, 20+len(payload))
	data[0] = 0x45
	data[9] = protocol
	copy(data[12:16], source[:])
	copy(data[16:20], destination[:])
	copy(data[20:], payload)
	return data
}

func ports(sourcePort, destinationPort uint16) []byte {
	payload := make([]byte, 20)
	binary.BigEndian.PutUint16(payload[0:2], sourcePort)
	binary.BigEndian.PutUint16(payload[2:4], destinationPort)
	return payload
}

func icmp(icmpType uint8, id uint16) []byte {
	payload := make([]byte, 8)
	payload[0] = icmpType
	binary.BigEndian.PutUint16(payload[4:6], id)
	return payload
}

func TestInboundOnlyToAllowedPorts(t *testing.T) {
	f := New()
	f.SetInboundRules(map[string][]string{"100.64.0.2": {"22", "8000-8100"}})
	if !f.AllowInbound(packet(protocolTCP, peer, self, ports(50000, 22))) {
		t.Fatal("port 22 must be open")
	}
	if !f.AllowInbound(packet(protocolUDP, peer, self, ports(50000, 8050))) {
		t.Fatal("port 8050 is in the range")
	}
	if f.AllowInbound(packet(protocolTCP, peer, self, ports(50000, 3306))) {
		t.Fatal("port 3306 must be closed")
	}
}

func TestUnknownSourceIsDropped(t *testing.T) {
	f := New()
	f.SetInboundRules(map[string][]string{"100.64.0.2": {"*"}})
	stranger := [4]byte{100, 64, 0, 9}
	if f.AllowInbound(packet(protocolTCP, stranger, self, ports(1, 22))) {
		t.Fatal("a device that is not a peer must be dropped")
	}
}

func TestRepliesToOutgoingConnectionsPassWithoutInboundRule(t *testing.T) {
	f := New()
	f.SetInboundRules(map[string][]string{"100.64.0.2": nil})
	f.TrackOutbound(packet(protocolTCP, self, peer, ports(51000, 443)))
	if !f.AllowInbound(packet(protocolTCP, peer, self, ports(443, 51000))) {
		t.Fatal("the reply of our own connection must pass")
	}
	if f.AllowInbound(packet(protocolTCP, peer, self, ports(443, 51001))) {
		t.Fatal("another local port is not part of the connection")
	}
	if f.AllowInbound(packet(protocolTCP, peer, self, ports(50000, 22))) {
		t.Fatal("a new connection from a peer without inbound ports must be dropped")
	}
}

func TestTrackedFlowExpires(t *testing.T) {
	now := time.Now()
	f := New()
	f.now = func() time.Time { return now }
	f.SetInboundRules(map[string][]string{"100.64.0.2": nil})
	f.TrackOutbound(packet(protocolUDP, self, peer, ports(53000, 53)))
	now = now.Add(udpFlowTimeout + time.Second)
	if f.AllowInbound(packet(protocolUDP, peer, self, ports(53, 53000))) {
		t.Fatal("an expired UDP flow must not let packets in")
	}
}

func TestPingRules(t *testing.T) {
	f := New()
	f.SetInboundRules(map[string][]string{"100.64.0.2": nil})
	if f.AllowInbound(packet(protocolICMP, peer, self, icmp(icmpEchoRequest, 7))) {
		t.Fatal("a peer without inbound ports can not ping this machine")
	}
	f.TrackOutbound(packet(protocolICMP, self, peer, icmp(icmpEchoRequest, 7)))
	if !f.AllowInbound(packet(protocolICMP, peer, self, icmp(icmpEchoReply, 7))) {
		t.Fatal("the reply of our own ping must pass")
	}
	f.SetInboundRules(map[string][]string{"100.64.0.2": {"22"}})
	if !f.AllowInbound(packet(protocolICMP, peer, self, icmp(icmpEchoRequest, 8))) {
		t.Fatal("a peer with an inbound port can ping")
	}
}

func TestPortsParsing(t *testing.T) {
	if !ParsePorts([]string{"*"}).Contains(1) {
		t.Fatal("* means every port")
	}
	set := ParsePorts([]string{"22", " 80-81 ", "bad", "9-1", "70000"})
	if !set.Contains(22) || !set.Contains(81) || set.Contains(82) || set.Contains(9) {
		t.Fatal("unexpected port set")
	}
	if !ParsePorts(nil).IsEmpty() {
		t.Fatal("no ports means empty")
	}
}
