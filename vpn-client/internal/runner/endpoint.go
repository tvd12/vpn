package runner

import (
	"net"
	"strconv"

	"vpn-client/internal/api"
	"vpn-client/internal/netinfo"
)

const (
	endpointTypeLocal = "LOCAL"
	endpointTypeStun  = "STUN"
)

func orderedEndpoints(endpoints []api.Endpoint, localNetworks []netinfo.LocalNetwork) []string {
	answer := make([]string, 0, len(endpoints))
	seen := map[string]bool{}
	add := func(endpoint api.Endpoint) {
		value := joinEndpoint(endpoint)
		if !seen[value] {
			seen[value] = true
			answer = append(answer, value)
		}
	}
	for _, endpoint := range endpoints {
		if endpoint.EndpointType == endpointTypeLocal && isOnSameLan(endpoint.Address, localNetworks) {
			add(endpoint)
		}
	}
	for _, endpoint := range endpoints {
		if endpoint.EndpointType == endpointTypeStun {
			add(endpoint)
		}
	}
	for _, endpoint := range endpoints {
		if endpoint.EndpointType == endpointTypeLocal {
			add(endpoint)
		}
	}
	return answer
}

func chooseEndpoint(endpoints []api.Endpoint, localNetworks []netinfo.LocalNetwork) string {
	ordered := orderedEndpoints(endpoints, localNetworks)
	if len(ordered) == 0 {
		return ""
	}
	return ordered[0]
}

func isOnSameLan(address string, localNetworks []netinfo.LocalNetwork) bool {
	ip := net.ParseIP(address)
	if ip == nil {
		return false
	}
	for _, local := range localNetworks {
		if local.Network.Contains(ip) && !local.Address.Equal(ip) {
			return true
		}
	}
	return false
}

func joinEndpoint(endpoint api.Endpoint) string {
	return net.JoinHostPort(endpoint.Address, strconv.Itoa(endpoint.Port))
}

func localEndpoints(localNetworks []netinfo.LocalNetwork, port int) []api.Endpoint {
	answer := make([]api.Endpoint, 0, len(localNetworks))
	for _, local := range localNetworks {
		answer = append(answer, api.Endpoint{
			EndpointType: endpointTypeLocal,
			Address:      local.Address.String(),
			Port:         port,
		})
	}
	return answer
}
