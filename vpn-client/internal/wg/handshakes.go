package wg

import (
	"bufio"
	"strconv"
	"strings"
	"time"

	"vpn-client/internal/wgkey"
)

func parseHandshakes(state string) map[wgkey.Key]time.Time {
	answer := map[wgkey.Key]time.Time{}
	var current wgkey.Key
	hasPeer := false
	var seconds, nanos int64
	flush := func() {
		if !hasPeer {
			return
		}
		if seconds > 0 {
			answer[current] = time.Unix(seconds, nanos)
		} else {
			answer[current] = time.Time{}
		}
	}
	scanner := bufio.NewScanner(strings.NewReader(state))
	for scanner.Scan() {
		name, value, found := strings.Cut(scanner.Text(), "=")
		if !found {
			continue
		}
		switch name {
		case "public_key":
			flush()
			key, err := wgkey.ParseHex(value)
			hasPeer = err == nil
			current = key
			seconds, nanos = 0, 0
		case "last_handshake_time_sec":
			seconds, _ = strconv.ParseInt(value, 10, 64)
		case "last_handshake_time_nsec":
			nanos, _ = strconv.ParseInt(value, 10, 64)
		}
	}
	flush()
	return answer
}
