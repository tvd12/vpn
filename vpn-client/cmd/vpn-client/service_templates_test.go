package main

import (
	"strings"
	"testing"
)

func TestSystemdUnitRunsUpAsServiceAndDoesNotRestartOnBadArguments(t *testing.T) {
	unit := systemdUnit(serviceSpec{executable: "/usr/local/bin/vpn-client", home: "/srv/vpn 1"})
	for _, expected := range []string{
		`ExecStart="/usr/local/bin/vpn-client" up --service`,
		"Restart=on-failure",
		"RestartPreventExitStatus=2 3",
		`Environment="VPN_CLIENT_HOME=/srv/vpn 1"`,
		"After=network-online.target",
		"WantedBy=multi-user.target",
	} {
		if !strings.Contains(unit, expected) {
			t.Fatalf("missing %q in\n%s", expected, unit)
		}
	}
	if strings.Contains(systemdUnit(serviceSpec{executable: "/x"}), "Environment=") {
		t.Fatal("no Environment line without a custom home")
	}
}

func TestSystemdQuoteEscapesSpecifiers(t *testing.T) {
	if got := systemdQuote(`/opt/a "b"/100%`); got != `"/opt/a \"b\"/100%%"` {
		t.Fatalf("unexpected quoting %s", got)
	}
}

func TestLaunchdPlistKeepsAliveOnlyOnFailure(t *testing.T) {
	plist := launchdPlist(serviceSpec{executable: "/usr/local/bin/vpn-client&co"}, "/var/log/ezyplatform-vpn.log")
	for _, expected := range []string{
		"<string>org.youngmonkeys.ezyplatform-vpn</string>",
		"<string>/usr/local/bin/vpn-client&amp;co</string>",
		"<string>up</string>",
		"<string>--service</string>",
		"<key>SuccessfulExit</key>\n    <false/>",
		"<key>RunAtLoad</key>\n  <true/>",
		"<string>/var/log/ezyplatform-vpn.log</string>",
	} {
		if !strings.Contains(plist, expected) {
			t.Fatalf("missing %q in\n%s", expected, plist)
		}
	}
}
