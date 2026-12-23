package wg

import (
	"fmt"
	"net"
	"os/exec"
	"strings"
)

func parseNetwork(address, networkCidr string) (net.IP, *net.IPNet, error) {
	ip := net.ParseIP(address).To4()
	if ip == nil {
		return nil, nil, fmt.Errorf("invalid IPv4 address %q", address)
	}
	_, network, err := net.ParseCIDR(networkCidr)
	if err != nil {
		return nil, nil, fmt.Errorf("invalid network %q", networkCidr)
	}
	if !network.Contains(ip) {
		return nil, nil, fmt.Errorf("%s is not in %s", address, networkCidr)
	}
	return ip, network, nil
}

func runCommand(name string, args ...string) error {
	output, err := exec.Command(name, args...).CombinedOutput()
	if err != nil {
		return fmt.Errorf("%s %s: %w: %s", name, strings.Join(args, " "), err, strings.TrimSpace(string(output)))
	}
	return nil
}
