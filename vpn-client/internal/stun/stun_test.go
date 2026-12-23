package stun

import (
	"encoding/binary"
	"testing"
)

func response(id TransactionID, attributes ...[]byte) []byte {
	body := []byte{}
	for _, attribute := range attributes {
		body = append(body, attribute...)
	}
	message := make([]byte, headerSize)
	binary.BigEndian.PutUint16(message[0:2], typeBindingSuccess)
	binary.BigEndian.PutUint16(message[2:4], uint16(len(body)))
	binary.BigEndian.PutUint32(message[4:8], magicCookie)
	copy(message[8:20], id[:])
	return append(message, body...)
}

func xorMappedIPv4(ip [4]byte, port uint16) []byte {
	value := make([]byte, 12)
	binary.BigEndian.PutUint16(value[0:2], attributeXorMappedAddress)
	binary.BigEndian.PutUint16(value[2:4], 8)
	value[5] = familyIPv4
	binary.BigEndian.PutUint16(value[6:8], port^uint16(magicCookie>>16))
	cookie := make([]byte, 4)
	binary.BigEndian.PutUint32(cookie, magicCookie)
	for i := 0; i < 4; i++ {
		value[8+i] = ip[i] ^ cookie[i]
	}
	return value
}

func TestBindingRequestHasCookieAndTransaction(t *testing.T) {
	id, _ := NewTransactionID()
	request := BindingRequest(id)
	if len(request) != 20 || binary.BigEndian.Uint16(request[0:2]) != typeBindingRequest {
		t.Fatalf("bad request header %x", request)
	}
	if binary.BigEndian.Uint32(request[4:8]) != magicCookie || TransactionOf(request) != id {
		t.Fatal("cookie or transaction id missing")
	}
}

func TestParseXorMappedAddress(t *testing.T) {
	id, _ := NewTransactionID()
	packet := response(id, xorMappedIPv4([4]byte{203, 0, 113, 9}, 60001))
	address, err := ParseBindingSuccess(packet)
	if err != nil {
		t.Fatal(err)
	}
	if address.String() != "203.0.113.9:60001" {
		t.Fatalf("unexpected address %s", address)
	}
}

func TestWireGuardPacketsAreNotStun(t *testing.T) {
	handshake := make([]byte, 148)
	handshake[0] = 1
	binary.BigEndian.PutUint32(handshake[4:8], magicCookie)
	if IsBindingSuccess(handshake) {
		t.Fatal("a WireGuard handshake must never be taken for STUN")
	}
	data := make([]byte, 32)
	data[0] = 4
	if IsBindingSuccess(data) {
		t.Fatal("a WireGuard data packet must never be taken for STUN")
	}
}

func TestResponseWithoutAddressIsRejected(t *testing.T) {
	id, _ := NewTransactionID()
	if _, err := ParseBindingSuccess(response(id)); err == nil {
		t.Fatal("expected an error")
	}
	truncated := response(id, xorMappedIPv4([4]byte{1, 2, 3, 4}, 1))[:24]
	if _, err := ParseBindingSuccess(truncated); err == nil {
		t.Fatal("a truncated response must be rejected")
	}
}
