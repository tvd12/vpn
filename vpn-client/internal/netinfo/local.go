package netinfo

import (
	"net"
	"sort"
)

type LocalNetwork struct {
	Address net.IP
	Network *net.IPNet
}

func LocalIPv4Networks(excludeInterface string, excludeNetwork *net.IPNet) ([]LocalNetwork, error) {
	interfaces, err := net.Interfaces()
	if err != nil {
		return nil, err
	}
	answer := make([]LocalNetwork, 0)
	for _, item := range interfaces {
		if item.Name == excludeInterface ||
			item.Flags&net.FlagUp == 0 ||
			item.Flags&net.FlagLoopback != 0 {
			continue
		}
		addresses, err := item.Addrs()
		if err != nil {
			continue
		}
		for _, address := range addresses {
			network, ok := address.(*net.IPNet)
			if !ok {
				continue
			}
			if candidate, ok := toCandidate(network, excludeNetwork); ok {
				answer = append(answer, candidate)
			}
		}
	}
	sort.Slice(answer, func(i, j int) bool {
		return answer[i].Address.String() < answer[j].Address.String()
	})
	return answer, nil
}

func toCandidate(network *net.IPNet, excludeNetwork *net.IPNet) (LocalNetwork, bool) {
	ip := network.IP.To4()
	if ip == nil || ip.IsLoopback() || ip.IsLinkLocalUnicast() || ip.IsUnspecified() || ip.IsMulticast() {
		return LocalNetwork{}, false
	}
	if excludeNetwork != nil && excludeNetwork.Contains(ip) {
		return LocalNetwork{}, false
	}
	return LocalNetwork{
		Address: ip,
		Network: &net.IPNet{IP: ip.Mask(network.Mask), Mask: network.Mask},
	}, true
}
