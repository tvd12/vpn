package wg

import (
	"net"
	"strconv"
)

func interfaceName() string {
	return "EzyPlatform VPN"
}

func configureInterface(name, address, networkCidr string, mtu int) error {
	ip, network, err := parseNetwork(address, networkCidr)
	if err != nil {
		return err
	}
	if err := runCommand(
		"netsh", "interface", "ipv4", "set", "address",
		"name="+name, "source=static",
		"address="+ip.String(), "mask="+net.IP(network.Mask).String(),
	); err != nil {
		return err
	}
	return runCommand(
		"netsh", "interface", "ipv4", "set", "subinterface",
		name, "mtu="+strconv.Itoa(mtu), "store=active",
	)
}
