package stun

import (
	"crypto/rand"
	"encoding/binary"
	"errors"
	"net/netip"
)

const (
	headerSize                = 20
	magicCookie               = 0x2112A442
	typeBindingRequest        = 0x0001
	typeBindingSuccess        = 0x0101
	attributeMappedAddress    = 0x0001
	attributeXorMappedAddress = 0x0020
	familyIPv4                = 0x01
	familyIPv6                = 0x02
)

type TransactionID [12]byte

func NewTransactionID() (TransactionID, error) {
	var id TransactionID
	_, err := rand.Read(id[:])
	return id, err
}

func BindingRequest(id TransactionID) []byte {
	message := make([]byte, headerSize)
	binary.BigEndian.PutUint16(message[0:2], typeBindingRequest)
	binary.BigEndian.PutUint16(message[2:4], 0)
	binary.BigEndian.PutUint32(message[4:8], magicCookie)
	copy(message[8:20], id[:])
	return message
}

func IsBindingSuccess(packet []byte) bool {
	return len(packet) >= headerSize &&
		binary.BigEndian.Uint16(packet[0:2]) == typeBindingSuccess &&
		binary.BigEndian.Uint32(packet[4:8]) == magicCookie &&
		int(binary.BigEndian.Uint16(packet[2:4]))+headerSize <= len(packet)
}

func TransactionOf(packet []byte) TransactionID {
	var id TransactionID
	copy(id[:], packet[8:20])
	return id
}

func ParseBindingSuccess(packet []byte) (netip.AddrPort, error) {
	if !IsBindingSuccess(packet) {
		return netip.AddrPort{}, errors.New("not a STUN binding success response")
	}
	length := int(binary.BigEndian.Uint16(packet[2:4]))
	body := packet[headerSize : headerSize+length]
	var mapped netip.AddrPort
	for len(body) >= 4 {
		attributeType := binary.BigEndian.Uint16(body[0:2])
		attributeLength := int(binary.BigEndian.Uint16(body[2:4]))
		if 4+attributeLength > len(body) {
			break
		}
		value := body[4 : 4+attributeLength]
		switch attributeType {
		case attributeXorMappedAddress:
			if address, ok := parseAddress(value, true, packet[4:20]); ok {
				return address, nil
			}
		case attributeMappedAddress:
			if address, ok := parseAddress(value, false, nil); ok {
				mapped = address
			}
		}
		padded := (attributeLength + 3) &^ 3
		if 4+padded > len(body) {
			break
		}
		body = body[4+padded:]
	}
	if mapped.IsValid() {
		return mapped, nil
	}
	return netip.AddrPort{}, errors.New("the STUN response has no mapped address")
}

func parseAddress(value []byte, xored bool, cookieAndID []byte) (netip.AddrPort, bool) {
	if len(value) < 4 {
		return netip.AddrPort{}, false
	}
	port := binary.BigEndian.Uint16(value[2:4])
	if xored {
		port ^= uint16(magicCookie >> 16)
	}
	switch value[1] {
	case familyIPv4:
		if len(value) < 8 {
			return netip.AddrPort{}, false
		}
		var ip [4]byte
		copy(ip[:], value[4:8])
		if xored {
			for i := range ip {
				ip[i] ^= cookieAndID[i]
			}
		}
		return netip.AddrPortFrom(netip.AddrFrom4(ip), port), true
	case familyIPv6:
		if len(value) < 20 {
			return netip.AddrPort{}, false
		}
		var ip [16]byte
		copy(ip[:], value[4:20])
		if xored {
			for i := range ip {
				ip[i] ^= cookieAndID[i]
			}
		}
		return netip.AddrPortFrom(netip.AddrFrom16(ip), port), true
	}
	return netip.AddrPort{}, false
}
