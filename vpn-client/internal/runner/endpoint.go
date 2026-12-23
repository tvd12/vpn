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

func chooseEndpoint(endpoints []api.Endpoint, localNetworks []netinfo.LocalNetwork) string {
	for _, endpoint := range endpoints {
		if endpoint.EndpointType != endpointTypeLocal {
			continue
		}
		ip := net.ParseIP(endpoint.Address)
		if ip == nil {
			continue
		}
		for _, local := range localNetworks {
			if local.Network.Contains(ip) && !local.Address.Equal(ip) {
				return joinEndpoint(endpoint)
			}
		}
	}
	for _, endpoint := range endpoints {
		if endpoint.EndpointType == endpointTypeStun {
			return joinEndpoint(endpoint)
		}
	}
	for _, endpoint := range endpoints {
		if endpoint.EndpointType == endpointTypeLocal {
			return joinEndpoint(endpoint)
		}
	}
	return ""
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
