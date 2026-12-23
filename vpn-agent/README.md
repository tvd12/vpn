# vpn-agent

The agent of the `vpn` plugin: a Go program (standard library only for now, one static binary) that joins a machine to the private WireGuard network managed by an EzyPlatform site. This first part only registers the machine; bringing the tunnel up comes in the next steps of `docs/plans/plan-vpn.md`.

## Commands

- `vpn-agent login --site https://admin.example.com [--no-browser] [--port N]`: EzyLogin CLI login (OAuth code + PKCE with a `127.0.0.1` callback) on the admin of the site. On a server without a browser, run with `--no-browser --port 18080`, forward the port (`ssh -L 18080:127.0.0.1:18080 server`) and open the printed URL on your computer.
- `vpn-agent register [--site URL] [--name NAME] [--force]`: creates the WireGuard key of the machine (X25519, kept in `private.key`), sends only the public key to `POST /vpn/api/v1/agent/register` with the admin token, saves the device token, the IP address and the network settings, then removes the admin token. Without a login, set `VPN_AGENT_ENROLLMENT_KEY` (or `--enrollment-key`, which other users of the machine can see in the process list) to register with `POST /vpn/api/v1/agent/enroll`. `--force` registers again with a new key; revoke the old device on the site.
- `vpn-agent status [--offline]`: the saved state, and the state on the site (`GET /vpn/api/v1/agent/me`).
- `vpn-agent logout`: removes the admin token from this machine.

Exit codes: `0` ok, `1` error, `2` invalid arguments, `3` not logged in, the token or enrollment key is rejected, or the device is revoked or disabled.

## Files

`/etc/ezyplatform-vpn` (Linux), `/Library/Application Support/EzyPlatform VPN` (macOS), `%ProgramData%\EzyPlatform VPN` (Windows), or `VPN_AGENT_HOME`: `config.json` (site, device, device token) and `private.key`, both mode 600 in a 700 folder. Writing there needs root/administrator.

## Build and test

```bash
go test ./...
./build.sh
```
