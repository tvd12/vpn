package wg

import (
	"golang.zx2c4.com/wireguard/tun"

	"vpn-client/internal/filter"
)

type filteredTUN struct {
	tun.Device
	filter *filter.Filter
}

func (t *filteredTUN) Read(bufs [][]byte, sizes []int, offset int) (int, error) {
	count, err := t.Device.Read(bufs, sizes, offset)
	for i := 0; i < count; i++ {
		t.filter.TrackOutbound(bufs[i][offset : offset+sizes[i]])
	}
	return count, err
}

func (t *filteredTUN) Write(bufs [][]byte, offset int) (int, error) {
	allowed := make([][]byte, 0, len(bufs))
	for _, buf := range bufs {
		if len(buf) > offset && t.filter.AllowInbound(buf[offset:]) {
			allowed = append(allowed, buf)
		}
	}
	if len(allowed) == 0 {
		return len(bufs), nil
	}
	if _, err := t.Device.Write(allowed, offset); err != nil {
		return 0, err
	}
	return len(bufs), nil
}
