package wg

import (
	"strconv"
)

func interfaceName() string {
	return "utun"
}

func configureInterface(name, address, networkCidr string, mtu int) error {
	ip, network, err := parseNetwork(address, networkCidr)
	if err != nil {
		return err
	}
	if err := runCommand(
		"ifconfig", name, "inet", ip.String(), ip.String(),
		"netmask", "255.255.255.255", "mtu", strconv.Itoa(mtu), "up",
	); err != nil {
		return err
	}
	return runCommand("route", "-q", "-n", "add", "-inet", network.String(), "-interface", name)
}
