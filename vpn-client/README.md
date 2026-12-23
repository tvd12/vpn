# vpn-client

The client of the `vpn` plugin: a Go program (one static binary, WireGuard from `golang.zx2c4.com/wireguard`) that joins a machine to the private WireGuard network managed by an EzyPlatform site. Two machines that are both behind a symmetric NAT (some 4G and corporate networks) can not reach each other until the relay of phase 2.

## Commands

- `vpn-client login --site https://admin.example.com [--no-browser] [--port N]`: EzyLogin CLI login (OAuth code + PKCE with a `127.0.0.1` callback) on the admin of the site. On a server without a browser, run with `--no-browser --port 18080`, forward the port (`ssh -L 18080:127.0.0.1:18080 server`) and open the printed URL on your computer.
- `vpn-client register [--site URL] [--name NAME] [--force]`: creates the WireGuard key of the machine (X25519, kept in `private.key`), sends only the public key to `POST /vpn/api/v1/agent/register` with the admin token, saves the device token, the IP address and the network settings, then removes the admin token. Without a login, set `VPN_CLIENT_ENROLLMENT_KEY` (or `--enrollment-key`, which other users of the machine can see in the process list) to register with `POST /vpn/api/v1/agent/enroll`. `--force` registers again with a new key; revoke the old device on the site.
- `vpn-client status [--offline]`: the saved state, and the state on the site (`GET /vpn/api/v1/agent/me`).
- `sudo vpn-client up [--verbose]`: creates the network interface (`ezyvpn0` on Linux, the next `utun` on macOS, `EzyPlatform VPN` with Wintun on Windows), gives it the device address and the network route, starts WireGuard (wireguard-go) on a UDP port picked once in 40000-59999 and kept in `config.json`, then every poll interval asks a STUN server for the public address of the WireGuard UDP port (on the same socket, so the NAT mapping is the one peers will use), sends a heartbeat with the LAN and public addresses of the machine and, when the peer version changes, fetches the peers and applies only what changed (existing sessions are kept). A peer is tried on its address in the same LAN first, then its public address, then its other LAN addresses; when there is no handshake for 20 seconds the next address is tried. Incoming traffic from a peer only reaches the ports its access rules open (`inboundPorts`), except replies to connections this machine opened. It runs until Ctrl+C / `SIGTERM`; a revoked or disabled device stops it with exit code 3.
- `sudo vpn-client down`: stops the running `up` (pid file `vpn-client.pid`).
- `sudo vpn-client rotate-key`: replaces the WireGuard key. When `up` runs, it leaves a `rotate-key.request` file that the running client handles at its next sync; otherwise it changes the key directly. The new key is kept in `private.key.new` until the site accepts it (`PUT /vpn/api/v1/agent/key`).
- While `up` runs, the device token is renewed (`POST /vpn/api/v1/agent/token/renew`) when a third of its lifetime is left, and new settings from the heartbeat (poll interval, STUN servers, MTU after a restart) are saved to `config.json`.
- `sudo vpn-client install-service [--no-start]`: copies the program to `/usr/local/bin/vpn-client` (Linux, macOS) or `%ProgramFiles%\EzyPlatform VPN\vpn-client.exe` (Windows, run as administrator), then installs and starts `vpn-client up --service` as a system service: the systemd unit `ezyplatform-vpn` (logs: `journalctl -u ezyplatform-vpn -f`), the launchd daemon `org.youngmonkeys.ezyplatform-vpn` (logs: `/var/log/ezyplatform-vpn.log`) or the Windows service `EzyPlatformVPN` (logs: `vpn-client.log` in the config folder). The service starts with the system and restarts after a failure; a revoked or disabled device stops it without restart. Running it again with a newer program upgrades the installed one.
- `sudo vpn-client uninstall-service`: stops and removes the service, keeps the program and the config folder.
- `vpn-client logout`: removes the admin token from this machine.

Exit codes: `0` ok, `1` error, `2` invalid arguments, `3` not logged in, the token or enrollment key is rejected, or the device is revoked or disabled.

## Files

`/etc/ezyplatform-vpn` (Linux), `/Library/Application Support/EzyPlatform VPN` (macOS), `%ProgramData%\EzyPlatform VPN` (Windows), or `VPN_CLIENT_HOME`: `config.json` (site, device, device token) and `private.key`, both mode 600 in a 700 folder. Writing there needs root/administrator.

## Build and test

```bash
go mod tidy
go test ./...
./build.sh
```

Linux needs `iproute2` (`ip`) and `/dev/net/tun`. On Windows, `wintun.dll` 0.14.1 (https://www.wintun.net, Prebuilt Binaries License) is embedded in `vpn-client.exe` unchanged and written next to it with `wintun-LICENSE.txt` by `up` and `install-service`; `build.sh` downloads it and checks its sha256.
