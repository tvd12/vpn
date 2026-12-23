package wg

import (
	"strconv"
)

func interfaceName() string {
	return "ezyvpn0"
}

func configureInterface(name, address, networkCidr string, mtu int) error {
	ip, network, err := parseNetwork(address, networkCidr)
	if err != nil {
		return err
	}
	prefix, _ := network.Mask.Size()
	if err := runCommand("ip", "link", "set", "dev", name, "mtu", strconv.Itoa(mtu)); err != nil {
		return err
	}
	if err := runCommand("ip", "address", "replace", ip.String()+"/"+strconv.Itoa(prefix), "dev", name); err != nil {
		return err
	}
	return runCommand("ip", "link", "set", "dev", name, "up")
}
