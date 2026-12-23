# Plan: VPN mesh (2 máy thông nhau qua WireGuard, EzyPlatform điều phối)

Trạng thái (2026-12-23): các quyết định ở mục 2 đã chốt. Đã dựng khung project. Bước 1–7 xong phần code (6 bảng, các lớp dữ liệu, phân trang, index appender, 3 màn admin, màn settings, xác thực device token, đăng ký thiết bị, cấp IP, mạng mặc định, enrollment key, duyệt/tắt/thu hồi thiết bị, heartbeat, danh sách peer theo luật, đổi key, `peer_version`), chưa build/test. Phần server của giai đoạn 1 đã đủ API cho agent. Bước 8–11 (client Go `vpn-client`: `login`, `register`, `status`, `up`, `down`, WireGuard, poll và áp peer, STUN chung socket, thử endpoint, lọc port chiều vào, `install-service`/`uninstall-service`) xong phần code, chưa chạy `go mod tidy`/`go test`/build. Bước 12 (gia hạn device token, heartbeat trả settings, online/offline trên màn thiết bị, lệnh `rotate-key`) xong phần code, chưa build/test. Bước 13 xong phần đóng gói (`tool.json`, `wintun.dll` nhúng trong exe, `build.sh` ra zip cho chợ). Ngày 2026-12-23: `go vet`/`go test ./...` của `vpn-client` đạt hết, `build.sh` build đủ 6 nền tảng và ra `dist/vpn-client-0.0.1.zip`; `mvn clean install` (cả checkstyle) đạt cho `vpn-sdk` và `vpn-admin-plugin`. Chưa chạy IT, chưa khởi động admin, chưa chạy phase kiểm thử T0–T7. Phát hành lên chợ chờ kiểm thử và user đồng ý. Chưa chạy phase kiểm thử nào. SQL: bảng mới nằm ở `vpn-admin-plugin/src/main/resources/scripts/scripts.sql` (plugin chưa phát hành, nên chưa cần file ALTER).

## 1. Bối cảnh

- EzyPlatform chưa có tính năng VPN nào. `ezyplatform-apps/tools` hiện có `ezyai-agent`, `ezyplatform-backup`, `ezyplatform-disk-space`, `ezyplatform-scanner`, `ezyplatform-tool-sample`, không có tool mạng.
- Mục tiêu: người dùng cài một agent lên mỗi máy (laptop, server, VPS), đăng nhập vào site EzyPlatform, rồi các máy được phép sẽ thấy nhau qua địa chỉ IP riêng (ví dụ `100.64.0.2` ping được `100.64.0.3`), kể cả khi cả hai đều nằm sau NAT.
- Một tool Go đứng một mình chỉ làm được khi có ít nhất một máy mở được port UDP và người dùng tự trao đổi key. Muốn tự động thì cần một máy chủ điều phối. Máy chủ này không chuyển dữ liệu mà chỉ làm 4 việc:
  1. Đăng ký thiết bị và public key.
  2. Cấp IP trong mạng ảo.
  3. Phân quyền máy nào được nối với máy nào.
  4. Trao đổi endpoint (IP:port public) giữa các máy.
- Dữ liệu đi thẳng giữa 2 máy (P2P) sau khi đục được NAT. Nếu NAT đối xứng (symmetric NAT, hay gặp trên 4G hoặc mạng công ty) thì không đục được và cần relay. Relay để sang giai đoạn 2.

## 2. Quyết định đã chốt

1. Thành phần của giai đoạn 1: `vpn-sdk`, `vpn-admin-plugin` và agent Go `vpn-client`. Chưa làm socket plugin, web plugin hay relay. (đã chốt 2026-12-23)
2. Người sở hữu thiết bị là admin. Admin đăng ký máy của mình hoặc tạo enrollment key cho server không có trình duyệt. Thiết bị của user thường (cần web plugin) để giai đoạn 2. (đã chốt 2026-12-23)
3. Giao thức đường hầm là WireGuard. Agent dùng thư viện `golang.zx2c4.com/wireguard` (wireguard-go, chạy userspace, có TUN) và `wgctrl`. Không tự cài đặt phần mã hoá.
4. Signaling dùng HTTP:
   - Agent gọi API của admin plugin bằng device token.
   - Agent poll danh sách peer mỗi `vpn_poll_interval_seconds` giây, hỗ trợ long-poll bằng tham số `version`.
   - Không cần socket.
5. Dải địa chỉ:
   - IPv4 lấy trong `100.64.0.0/10` (CGNAT, RFC 6598) để tránh trùng với mạng LAN `192.168.x.x`/`10.x.x.x` (RFC 1918).
   - IPv6 dùng ULA `fd00::/8` (RFC 4193); làm sau, cột để sẵn.
6. Private key sinh ra trên máy và không bao giờ rời khỏi máy. Server chỉ giữ public key.
7. Phân quyền mặc định là chặn hết (deny). Admin tạo luật theo tag hoặc theo thiết bị. Server chỉ trả về cho mỗi máy những peer mà máy đó được phép thấy.
8. Thiết bị mới ở trạng thái `PENDING` cho tới khi admin duyệt, nếu setting `vpn_require_device_approval = true`. Thiết bị đăng ký bằng enrollment key được duyệt sẵn.
9. Tên project là `vpn`, package `org.youngmonkeys.vpn`, tiền tố lớp `Vpn`, bảng `vpn_*`. (đã chốt 2026-12-23: giữ tên `vpn`)
10. Agent Go nằm ngay trong project này, ở `vpn/vpn-client` (Go module riêng, không đưa vào `ezyplatform-apps/tools`). Relay giai đoạn 2 cũng để ở đây (`vpn/vpn-relay`). Phát hành lên chợ dạng TOOL. (đã chốt 2026-12-23) Tên tool là `vpn-client` (đổi từ `vpn-agent` ngày 2026-12-23 để không bị nhầm với `ezyai-agent`); phía server vẫn gọi là agent API (`/vpn/api/v1/agent/...`).

## 3. Chuẩn và RFC phải theo

Không cần tự cài một RFC nào từ đầu. Các chuẩn bên dưới đều có thư viện Go dùng sẵn. Việc của mình là dùng đúng và không tự chế giao thức thay thế.

| Phần | Chuẩn | Áp dụng thế nào |
|---|---|---|
| Đường hầm | WireGuard (không phải RFC; có whitepaper và chuẩn Noise `Noise_IKpsk2`) | Dùng wireguard-go, giữ tương thích với WireGuard chính thức để máy Linux dùng được kernel module, máy khác dùng app WireGuard |
| Mã hoá (nằm trong WireGuard) | RFC 7748 (X25519), RFC 8439 (ChaCha20-Poly1305), RFC 7693 (BLAKE2s), RFC 5869 (HKDF) | Thư viện lo; key dạng base64 32 byte như `wg genkey` |
| Tìm IP:port public | STUN, RFC 8489 (thay RFC 5389) | Agent chỉ là STUN client gửi Binding Request, dùng `pion/stun`. Gói STUN phải đi chung socket UDP với WireGuard, nếu không NAT sẽ cấp port khác |
| Hành vi NAT, đục NAT | RFC 4787 (NAT với UDP), RFC 5128 (P2P qua NAT) | Tham khảo để phân loại NAT, đặt keepalive 25 giây (WireGuard `PersistentKeepalive`) |
| Gom và thử endpoint | ICE, RFC 8445 | Chỉ lấy ý tưởng: endpoint LAN, endpoint STUN, endpoint relay. Không cài ICE đầy đủ |
| Relay (giai đoạn 2) | TURN, RFC 8656, hoặc relay riêng chuyển gói WireGuard đã mã hoá | Chốt ở giai đoạn 2. Dù chọn cách nào, relay cũng không đọc được dữ liệu |
| Dải IP | RFC 6598, RFC 1918, RFC 4193 | Như quyết định 5 |
| Đăng nhập agent | OAuth 2.0 (RFC 6749) + PKCE (RFC 7636), như EzyLogin CLI | Máy có trình duyệt thì đăng nhập kiểu EzyLogin CLI. Server không có trình duyệt thì dùng enrollment key; Device Authorization Grant (RFC 8628) để sau nếu cần |
| MTU | Mặc định của WireGuard | Đặt MTU của TUN là 1420; cho cấu hình được khi mạng có PPPoE hoặc 4G |

## 4. Mô hình nghiệp vụ

### 4.1 Đối tượng

- Mạng (`vpn_networks`): một dải IP và một tập thiết bị. Giai đoạn 1 có một mạng mặc định, tạo lúc cài.
- Thiết bị (`vpn_devices`): một máy chạy agent. Mỗi thiết bị có public key, IP trong mạng, tag và trạng thái.
- Endpoint (`vpn_device_endpoints`): các địa chỉ có thể dùng để tới thiết bị. Loại `LOCAL` là IP LAN, `STUN` là IP:port public, `RELAY` để giai đoạn 2.
- Luật truy cập (`vpn_access_rules`): nguồn (tag hoặc thiết bị) được tới đích (tag hoặc thiết bị), có thể giới hạn port.
- Enrollment key (`vpn_enrollment_keys`): khoá để server tự đăng ký mà không cần trình duyệt. Có hạn dùng, dùng một lần hoặc nhiều lần, gắn sẵn tag.
- Device token (`vpn_device_tokens`): token của agent, lưu dạng hash, theo cách làm access token hash của platform.

### 4.2 Luồng

| Hành động | Ai làm | Tác động |
|---|---|---|
| `vpn-client login` | Admin, trên máy cần thêm | Đăng nhập kiểu EzyLogin CLI và nhận admin token tạm thời |
| `vpn-client up` lần đầu | Agent | Sinh cặp key, gọi `register` với admin token hoặc enrollment key. Server tạo thiết bị, cấp IP, trả về device token. Agent lưu device token và bỏ admin token |
| Duyệt thiết bị | Admin, trên màn Devices | Chuyển `PENDING` sang `ACTIVE` |
| Heartbeat và báo endpoint | Agent, mỗi lần poll | Cập nhật `last_seen_at` và danh sách endpoint |
| Lấy peer | Agent, mỗi lần poll | Trả về các peer `ACTIVE` mà luật cho phép, kèm public key, allowed IPs và endpoint |
| Tắt hoặc thu hồi thiết bị | Admin | Thiết bị biến khỏi danh sách peer của máy khác trong một chu kỳ poll. Device token bị vô hiệu |
| Đổi key | Agent | Gửi public key mới. Server tăng `version` để các peer cập nhật |

### 4.3 Enum

- `VpnDeviceStatus`: `PENDING`, `ACTIVE`, `DISABLED`, `REVOKED`.
- `VpnEndpointType`: `LOCAL`, `STUN`, `RELAY`.
- `VpnAccessRuleTargetType`: `ALL`, `TAG`, `DEVICE`.
- `VpnNetworkStatus`, `VpnEnrollmentKeyStatus`, `VpnDeviceTokenStatus`: `ACTIVE`, `INACTIVE`.

## 5. Settings (màn settings, skill `ezyplatform-admin-settings-page`)

| Key | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `vpn_require_device_approval` | boolean | `true` | Thiết bị đăng ký bằng admin token phải chờ admin duyệt |
| `vpn_poll_interval_seconds` | int | `15` | Chu kỳ agent poll peer |
| `vpn_device_offline_after_seconds` | int | `120` | Không heartbeat quá thời gian này thì coi là offline |
| `vpn_stun_servers` | danh sách, ngăn bằng dấu phẩy | `stun.cloudflare.com:3478,stun.l.google.com:19302` | STUN server agent dùng |
| `vpn_tun_mtu` | int | `1420` | MTU gửi cho agent |
| `vpn_device_token_expiration_days` | int | `365` | Hạn của device token, agent tự gia hạn khi gần hết hạn |

## 6. Tích hợp

- Đăng nhập: agent dùng cùng luồng với EzyLogin CLI (`~/.claude/skills/ezylogin-cli`) để lấy admin token. Cần kiểm tra luồng đó cho client_id riêng của `vpn-client`.
- Xác thực device token ở admin plugin: các API `/vpn/api/v1/agent/**` không dùng phiên admin mà dùng device token trong header `X-Vpn-Device-Token`. URI được đăng ký vào `AdminAutoPassUriTemplateManager` (giống recorder của plugin `meeting`), token được kiểm trong `AdminVpnAgentValidator`.
- Giai đoạn 2:
  - Web plugin để user thường tự thêm máy.
  - App Mac/iOS dùng `NEPacketTunnelProvider` và WireGuardKit, gọi cùng agent API.
  - `vpn-relay`.

## 7. Dữ liệu (`scripts.sql`)

- `vpn_networks`: `id`, `name`, `ipv4_cidr` (`100.64.0.0/10`), `ipv6_cidr`, `peer_version`, `status`, `created_at`, `updated_at`. UNIQUE (`name`).
- `vpn_devices`:
  - Cột: `id`, `network_id`, `owner_type` (tên bảng của chủ sở hữu: bảng admin ở giai đoạn 1, bảng user ở giai đoạn 2), `owner_id`, `name`, `hostname`, `os`, `agent_version`, `public_key` (varchar 64), `ipv4_address`, `ipv6_address`, `tags` (varchar, ngăn bằng dấu phẩy), `status`, `last_seen_at`, `key_updated_at`, `created_at`, `updated_at`.
  - Ràng buộc: UNIQUE (`public_key`), UNIQUE (`network_id`, `ipv4_address`).
  - Index: (`network_id`, `status`, `id`), (`owner_type`, `owner_id`, `status`, `id`).
- `vpn_device_endpoints`: `id`, `device_id`, `endpoint_type`, `address` (varchar 100), `port`, `status`, `created_at`, `updated_at`. UNIQUE (`device_id`, `endpoint_type`, `address`, `port`).
- `vpn_device_tokens`: `id`, `device_id`, `token_hash`, `status`, `expired_at`, `last_used_at`, `created_at`, `updated_at`. UNIQUE (`token_hash`), index (`device_id`, `status`).
- `vpn_access_rules`: `id`, `network_id`, `source_type`, `source_value`, `destination_type`, `destination_value`, `ports` (varchar, `*` hoặc `22,443`), `priority`, `status`, `created_at`, `updated_at`. Index (`network_id`, `status`, `priority`, `id`).
- `vpn_enrollment_keys`: `id`, `network_id`, `name`, `key_hash`, `key_prefix` (để hiển thị), `usage_type` (`ONE_TIME`/`REUSABLE`, enum `VpnEnrollmentKeyUsageType`), `tags`, `used_count`, `expired_at`, `status`, `created_at`, `updated_at`. UNIQUE (`key_hash`).
- Cột `peer_version` trên `vpn_networks`: tăng mỗi khi thiết bị, endpoint hoặc luật thay đổi, để agent long-poll biết có gì mới.

## 8. Service chung trong SDK

- `VpnIpAllocator`: cấp IP trống kế tiếp trong CIDR của mạng. UNIQUE (`network_id`, `ipv4_address`) chặn cấp trùng khi chạy đồng thời; trùng thì thử lại.
- `VpnDeviceRegistrationService`: đăng ký (bằng admin hoặc enrollment key), cấp token, đổi key, thu hồi.
- `VpnPeerService`: tính danh sách peer cho một thiết bị theo luật truy cập, kèm endpoint mới nhất và `version`.
- `VpnDeviceTokenService`: sinh token ngẫu nhiên, lưu SHA-256, kiểm token, gia hạn.

## 9. Màn hình admin (menu "VPN")

- Thiết bị (`/devices`): lọc theo từ khoá, trạng thái và tag. Hành động: duyệt, tắt, thu hồi, sửa tên/tag, xem chi tiết (endpoint, last seen, các peer nhìn thấy).
- Luật truy cập (`/access-rules`): CRUD, kèm phần xem trước "thiết bị A thấy những ai".
- Enrollment key (`/enrollment-keys`): tạo (hiện key một lần duy nhất), thu hồi.
- Mạng (`/networks`): giai đoạn 1 chỉ xem và sửa mạng mặc định.
- Settings (`/settings`), có index appender cho thiết bị.

## 10. Agent API (admin plugin, `/vpn/api/v1/agent`)

- `POST /register`: header là admin token hoặc enrollment key. Body: `name`, `hostname`, `os`, `agentVersion`, `publicKey`. Trả về `deviceId`, `deviceToken`, `ipv4Address`, `networkCidr`, `mtu`, `stunServers`, `pollIntervalSeconds`.
- `PUT /heartbeat`: dùng device token. Body `{endpoints: [{endpointType: LOCAL|STUN, address, port}]}` (tối đa 16, address là IP literal). Thay toàn bộ endpoint của thiết bị; có thay đổi thì tăng `peer_version`. Trả về `{status, version, mtu, stunServers, pollIntervalSeconds, deviceTokenExpiredAt}`.
- `POST /token/renew`: dùng device token hiện tại, cấp token mới theo `vpn_device_token_expiration_days` và rút hạn token cũ còn tối đa 24 giờ. Trả về `{deviceToken, deviceTokenExpiredAt}`.
- `GET /peers?version=`: dùng device token. Nếu `version` bằng `peer_version` hiện tại thì trả `{version, changed: false, peers: []}` ngay (poll có điều kiện, chưa giữ kết nối kiểu long-poll). Ngược lại trả `{version, changed: true, peers: [{deviceId, name, publicKey, ipv4Address, allowedIps, endpoints, online, outboundPorts, inboundPorts}]}`. Thiết bị không ở `ACTIVE` nhận danh sách rỗng.
- `PUT /key`: dùng device token. Body `{publicKey}`. Trả 204 và tăng `peer_version`.
- `GET /me` (đã có từ bước 5): dùng device token. Trả về `id`, `networkId`, `name`, `ipv4Address`, `status`.
- Header device token: `X-Vpn-Device-Token`. Mọi URI ở đây phải có trong `AdminVpnAgentUris.AUTO_PASS_URIS`.

## 11. Agent Go (`vpn-client`)

- Cấu trúc: `cmd/vpn-client`, `internal/api`, `internal/config`, `internal/wg` (wireguard-go, TUN, wgctrl), `internal/stun`, `internal/service`.
- Lệnh: `login`, `up`, `down`, `status`, `install-service` / `uninstall-service` (systemd, launchd, Windows service).
- Cấu hình lưu ở `/etc/ezyplatform-vpn/` (Linux), `/Library/Application Support/EzyPlatform VPN/` (macOS) hoặc `%ProgramData%\EzyPlatform VPN\` (Windows). Private key chỉ root đọc được.
- Cần quyền root/admin để tạo TUN. Windows dùng Wintun.
- Đục NAT: chạy STUN trên cùng socket với WireGuard (custom `conn.Bind` tách gói STUN khỏi gói WireGuard). Thử lần lượt endpoint `LOCAL`, rồi `STUN`; khi handshake thành công thì giữ endpoint đó. Bật keepalive 25 giây.

## 12. Các bước thực hiện

### 12.1 Dựng khung

1. Viết `scripts.sql` và sinh lớp dữ liệu cho mọi bảng (`ezyplatform-gen-layers`).
2. Sinh pagination cho thiết bị, luật truy cập, enrollment key (`ezyplatform-pagination`) và index appender cho thiết bị (`ezyplatform-keyword-suggest`).
3. Sinh màn admin (`ezyplatform-gen-admin-screens`), menu, i18n en/vi.
4. Làm màn settings (mục 5).

### 12.2 Tính năng

5. Xác thực device token cho `/vpn/api/v1/agent/**`; viết `VpnDeviceTokenService`.
6. `VpnIpAllocator` và `VpnDeviceRegistrationService`, API `register` (cả 2 cách: admin token và enrollment key), duyệt thiết bị trên màn hình.
7. API `heartbeat`, `peers`, `key`. `VpnPeerService` tính peer theo luật, `version` cho long-poll.
8. Agent Go phần 1: khung module, `login` (luồng EzyLogin CLI), sinh key, `register`, lưu cấu hình.
9. Agent Go phần 2: TUN và wireguard-go, `up`/`down`, áp danh sách peer, poll.
10. Agent Go phần 3: STUN chung socket, báo endpoint, thử endpoint, keepalive.
11. Agent Go phần 4: `install-service` cho 3 hệ điều hành, lệnh `status`.
12. Gia hạn device token, heartbeat trả về settings mới, trạng thái online/offline (tính khi đọc, không cần job), lệnh `rotate-key` trên client.
13. Đóng gói `tool.json` và phát hành agent (`release-ezyplatform-tool`), phát hành plugin (`release-ezyplatform-plugin`).

### 12.3 Giai đoạn 2 (chưa làm)

14. `vpn-relay` (Go): TURN hoặc relay riêng; agent tự chuyển sang relay khi không đục được NAT.
15. Web plugin cho user thường.
16. App Mac/iOS (Network Extension), DNS nội bộ (tên máy thay cho IP).

## 13. Quyết định thêm

(chưa có)

## 14. Kiểm thử

- T0: build, start admin plugin (`ezyplatform-run-startup`), bảng được tạo đúng, menu hiện.
- TE: e2e trên Chrome cho các màn thiết bị, luật, enrollment key, settings; kiểm cả `?lang=en` và `?lang=vi`.
- T1 đăng ký và cấp IP:
  - 1.1 Đăng ký bằng admin token: thiết bị `PENDING`, có IP.
  - 1.2 Đăng ký bằng enrollment key: thiết bị `ACTIVE`, có tag.
  - 1.3 10 thiết bị đăng ký đồng thời: không trùng IP.
  - 1.4 Enrollment key hết hạn hoặc đã dùng (key dùng một lần): bị từ chối.
- T2 agent API:
  - 2.1 Sai token hoặc token bị thu hồi: trả về 401.
  - 2.2 `peers` chỉ trả về peer mà luật cho phép.
  - 2.3 Gọi `peers` với `version` cũ: nhận dữ liệu mới ngay.
- T3 cùng mạng LAN: máy Mac và VM Linux ping và ssh được nhau qua IP `100.64.x.x`.
- T4 khác NAT: một máy dùng wifi nhà, một máy dùng hotspot 4G. Nối được, hoặc agent báo rõ là cần relay khi gặp NAT đối xứng.
- T5 thu hồi và tắt thiết bị: peer biến mất trong một chu kỳ poll; máy bị thu hồi gọi API nhận 401.
- T6 đổi key: kết nối khôi phục sau một chu kỳ poll.
- T7 service: agent tự chạy lại sau khi khởi động lại máy (Linux, macOS, Windows VM).

## 15. Ghi chú khi làm

### Dựng khung (2026-12-23): xong phần file, chưa build

- Project được copy cấu hình từ `products/database-management`: pom gốc, `checkstyle.xml`, `export*.sh/bat`, `assembly.xml`, `module.properties`, tài nguyên test, `VpnAdminPluginStartupTest`.
- Đã tạo sẵn `VpnTableNames`, `VpnEntityToModelConverter`, `VpnModelToEntityConverter` (SDK) và `AdminVpnEntityToModelConverter`, `AdminVpnModelToEntityConverter`, `AdminVpnModelToResponseConverter`, `AdminVpnRequestToModelConverter` (admin), còn rỗng, để `ezyplatform-gen-layers` vá vào.
- `menus.properties` mới có `top.vpn`; i18n mới có key `vpn`.
- Chưa `git init`.

### Bước 1 (2026-12-23): xong phần code, chưa build/test

- Sinh bằng `ezyplatform-gen-layers`, cấu hình ở `.claude/gen-layers.json` (`entityPrefix: Vpn`, `tablePrefix: vpn_`, `tableConstPrefix: TABLE_NAME_`), vì `VpnTableNames` lúc đầu rỗng nên script không tự nhận được. Spec để ở scratchpad, không lưu.
- 6 bảng trong `vpn-admin-plugin/src/main/resources/scripts/scripts.sql`: `vpn_networks`, `vpn_devices`, `vpn_device_endpoints`, `vpn_device_tokens`, `vpn_access_rules`, `vpn_enrollment_keys`. Mỗi bảng có entity, enum status, model, Save model, repository và service ở SDK và admin, cùng các hàm trong các converter dùng chung.
- Enum thêm: `VpnEndpointType`, `VpnAccessRuleTargetType` (dùng chung cho `source_type` và `destination_type`), `VpnEnrollmentKeyUsageType`.
- Request/response:
  - Không có request admin cho `DeviceEndpoint` (agent ghi) và `DeviceToken`.
  - `DeviceToken` không có response, vì không bao giờ trả hash ra ngoài.
  - Save request của `Device` chỉ có `name` và `tags`, vì admin chỉ sửa 2 trường này. Đăng ký thiết bị đi qua service riêng ở bước 6.
  - Save request của `EnrollmentKey` không có `keyHash`/`keyPrefix`; service sinh khoá ở bước 2/3.
- Gotcha: generator đổi `ipv4Cidr` thành `ipv_4_cidr`. Đã sửa tay thành `ipv4_cidr`, `ipv6_cidr`, `ipv4_address`, `ipv6_address` ở cả SQL và `@Column`. Thêm field có số thì phải kiểm lại.
- `ports` mặc định là `''` trong SQL. Ở bước 3/7, validator hoặc converter phải đổi rỗng thành `*` (mọi port).
- Chủ sở hữu thiết bị theo quy tắc chung (như ezyiot): `owner_type` (varchar 120, tên bảng, ví dụ bảng admin) + `owner_id`, không dùng `owner_admin_id`. Nhờ vậy giai đoạn 2 thêm thiết bị của user mà không phải sửa bảng. `ownerType`/`ownerId` không có trong Save model, nên service đăng ký ở bước 6 phải tự set.
- File SQL tên là `scripts.sql` (user yêu cầu), không phải `vpn.sql`.
- Bước sau cần thêm query theo index: thiết bị theo (`network_id`, `status`), token theo `token_hash`, luật theo (`network_id`, `status`, `priority`).

### Bước 2 (2026-12-23): xong phần code, chưa build/test

- Phân trang sinh bằng `gen_pagination.py` (`--id-orders both`) cho `VpnDevice`, `VpnAccessRule`, `VpnEnrollmentKey`: filter, sort order, parameter, converter, repository và service ở SDK và admin, cùng `AdminPagination*ServiceIT`. Không có web plugin nên không sinh phần web. `VpnNetwork` không phân trang, vì giai đoạn 1 chỉ có một mạng.
- Thứ tự sắp xếp và index dùng tới:
  - Thiết bị: `ID_DESC`, lọc `networkId` + `status` theo index (`network_id`, `status`, `id`), hoặc `ownerType` + `ownerId` + `status` theo index (`owner_type`, `owner_id`, `status`, `id`).
  - Luật truy cập: `PRIORITY_ASC_ID_ASC`, lọc `networkId` + `status`. Đã đổi index thành (`network_id`, `status`, `priority`, `id`).
  - Enrollment key: `ID_DESC`, lọc `networkId` + `status` theo index (`network_id`, `status`, `id`).
  - Nếu màn danh sách có lựa chọn "mọi trạng thái" (`status` null) thì MySQL phải filesort trong phạm vi một mạng. Chấp nhận được với số thiết bị của một mạng; khi nào cần thì thêm index (`network_id`, `id`).
- Các `Default*Filter` viết lại theo kiểu Builder tường minh (như `DefaultErpStockSerialFilter`) và chỉ chứa cột của bảng. Riêng thiết bị có `keywordPrefix` (join `DataIndex`, `dataType = TABLE_NAME_DEVICE`), được chuẩn hoá trong constructor bằng `VpnKeywords.toKeywordPrefix` (util mới, giống `ErpKeywords`).
- Index keyword cho thiết bị sinh bằng `ezyplatform-keyword-suggest` (`--only repo,appender,service,controller`):
  - `AdminVpnDeviceIndexAppender` đánh index `name`, `hostname`, `ipv4Address`, `os`, `tags` và id. Đã bỏ override `defaultStarted()` mà generator thêm vào.
  - Repository có `findByKeywordPrefix` và các query theo `updatedAt`. Service có `getDevicesByKeywordPrefix`, đã đổi tên từ `getVpnDevicesByKeywordPrefix`.
  - API `GET /vpn/api/v1/devices/suggest` (hoặc `/devices/search`) trả `AdminVpnDeviceResponse` qua converter.
- Gotcha: `gen_keyword_suggest.py` báo lỗi khi admin plugin chưa có controller nào trong `controller/api`. Đã tạo trước `AdminApiVpnDeviceController` (`@EzyFeature("vpn_management")`) rồi mới chạy.
- Còn lại cho bước 3/4:
  - JS autocomplete thiết bị (`--only js`, sau khi có `templates/vpn/scripts/suggestion.html`); dùng ở form luật truy cập khi chọn loại `DEVICE`.
  - Dòng `vpn_devices_index` trên màn settings, i18n `vpn_device_indexer` và `vpn_device_indexer_guide`.
  - Ô tìm keyword ở màn danh sách thiết bị.

### Bước 3 (2026-12-23): xong phần code, chưa build/test

- Sinh bằng `ezyplatform-gen-admin-screens`; cấu hình ở `.claude/gen-admin-screens.json` (`entityPrefix: Vpn`, `keyPrefix: vpn`). Template nằm ở `templates/vpn/network/<uri>/`, script chung ở `templates/vpn/network/scripts.html` (`vpn.getVpnLangQuery`, `vpn.formatVpnTimestamp`, date picker).
- 3 màn, menu đặt thẳng dưới `top.vpn`, không dùng menu group:
  - Thiết bị (`/vpn/devices`): chỉ đọc (danh sách và chi tiết), lọc keyword và trạng thái. API `GET /vpn/api/v1/devices`, `/devices/{id}`, `/devices/suggest`. Suggest đi qua controller service và decorator.
  - Luật truy cập (`/vpn/access-rules`) và enrollment key (`/vpn/enrollment-keys`): đủ danh sách, chi tiết, thêm, sửa, xoá, lọc theo trạng thái. `networkId` là input ẩn (giá trị 0 khi thêm mới).
- Mỗi màn có validator, model decorator, controller service, API controller và view controller. View controller gửi key i18n của enum: trạng thái, `VpnAccessRuleTargetType`, `VpnEnrollmentKeyUsageType`; key không có tiền tố (`all`, `tag`, `device`, `one_time`, `reusable`, `pending`, `disabled`, `revoked`...).
- Có thêm `AdminVpnValidators` và `AdminVpnDecorators`, copy từ EzyERP.
- i18n: key đặt theo giá trị, nhóm `# vpn`. File en chỉ giữ key không suy ra được từ tên key. `delete_confirmation` là key riêng của VPN vì platform không có.
- Thêm index `index_updated_at_id` (`updated_at`, `id`) cho `vpn_devices`, phục vụ appender.
- Gotcha của generator (để lần sau đỡ mất công):
  - Generator cần menu group manager/controller, `suggestion.html`, `AdminVpnPartnerValidator` (để lấy license Java) và `templates/vpn/partner/list.html` (license HTML). Đã tạo stub, chạy xong thì xoá.
  - Generator luôn sinh `AdminVpnInventoryWarehouseService` (phụ thuộc ecommerce) và block autocomplete sản phẩm trong `suggestion.html`. Đã xoá cả hai.
  - Filter trong spec cần key `name` (`{"name": "status"}`), không phải `type`.
  - Đã sửa launcher của skill dùng chung: thêm `tableConstPrefix`, tự dò từ `<Prefix>TableNames` (`TABLE_NAME_` ở đây, EzyERP vẫn là `TABLE_ERP_`).
  - Màn có form coi field không nằm trong form là input ẩn, nên field chỉ để hiển thị phải nằm ở màn `readonly`.
- Còn lại cho các bước sau:
  - Bước 4: dòng appender `vpn_devices_index` ở màn settings.
  - Bước 6:
    - Mạng mặc định (tạo khi cài hoặc lần đầu dùng); controller service điền `networkId` khi request gửi 0.
    - Sinh `keyHash`/`keyPrefix` cho enrollment key (generator NOTE: hai cột NOT NULL nhưng không có trong request) và hiện key đúng một lần sau khi tạo.
    - Màn thiết bị: sửa tên/tag, duyệt, tắt, thu hồi.
  - Bước 7: form luật truy cập dùng `vpn.registerVpnDeviceAutocomplete` khi loại là `DEVICE`; `ports` rỗng nghĩa là `*`.

### Bước 4 (2026-12-23): xong phần code, chưa build/test

- Sinh bằng `ezyplatform-admin-settings-page` (`gen_settings.py --full`), rồi ghép tay:
  - `VpnConstants` (SDK): các `SETTING_KEY_*` có tiền tố `vpn_`, các `DEFAULT_*`, và `DEFAULT_STUN_SERVERS` (`stun.cloudflare.com:3478`, `stun.l.google.com:19302`).
  - `VpnSettingService` (SDK, getter), `AdminVpnSettingService` (setter).
  - `AdminVpnSettingController` (`GET /vpn/settings`, có thêm `dataAppenderManager`), `AdminApiVpnSettingController` (`PUT /vpn/api/v1/settings`), `AdminSaveSettingsRequest`, `AdminSettingsValidator`.
  - Template `templates/vpn/setting/index.html`.
- 6 setting chia 2 nhóm:
  - Cài đặt thiết bị: `requireDeviceApproval`, `deviceOfflineAfterSeconds`, `deviceTokenExpirationDays`.
  - Cài đặt kết nối: `pollIntervalSeconds`, `stunServers`, `tunMtu`.
  - Validator kiểm khoảng giá trị (offline ≥ 30 giây, hạn token ≥ 1 ngày, poll 5–3600 giây, MTU 1280–1500) và kiểm mỗi STUN server có dạng `host:port` (port 1–65535).
- `getStunServers()` trả `DEFAULT_STUN_SERVERS` khi setting rỗng. Vì vậy trang settings luôn hiện danh sách mặc định; admin xoá trắng rồi lưu thì quay về mặc định.
- Đầu trang là mục "Cài đặt chỉ mục tìm kiếm" với dòng appender `vpn_devices_index` (fragment `data-appender` gồm `actions`, `modals`, `scripts`), ngăn với form bằng `<hr>`.
- i18n nhóm `# settings`:
  - File en chỉ giữ guide, câu thông báo và key có từ viết tắt (`stun_servers`, `tun_mtu`).
  - Platform không có `save_setting_hot_key_guide` và `save_successfully` (ecommerce/ezyarticle tự định nghĩa), nên VPN cũng tự định nghĩa.
  - Đơn vị dùng key `seconds` và `day_s` có sẵn của platform; generator sinh `second_s`, platform không có key này.
- Các bước sau đọc setting qua `VpnSettingService`: bước 6 dùng `isRequireDeviceApproval`, `getDeviceTokenExpirationDays`; bước 7 trả `pollIntervalSeconds`, `stunServers`, `tunMtu` cho agent; bước 12 dùng `getDeviceOfflineAfterSeconds`.

### Bước 5 (2026-12-23): xong phần code, chưa build/test

- Cách admin cho một API bỏ qua phiên đăng nhập: `AdminAuthenticationInterceptor` trả `true` ngay khi URI template nằm trong `AdminAutoPassUriTemplateManager`. Plugin thêm URI (kèm tiền tố module) trong một `@EzyConfigurationAfter` (mẫu: `AdminMeetingRecorderConfig` của `meeting`).
  - Vì vậy agent API thật là `/vpn/api/v1/agent/...`; đã sửa các chỗ ghi `/api/v1/vpn/agent` trong plan.
  - Controller agent không có `@Authenticated`/`@EzyFeature`.
- `AdminVpnAgentUris`:
  - `API_URI_PREFIX = /vpn/api/v1` và các URI con (`URI_AGENT_ME = /agent/me`).
  - `AUTO_PASS_URIS` là danh sách `AdminVpnAgentConfig` đăng ký. Mỗi endpoint agent mới (bước 6, 7) phải thêm hằng URI vào đây; nếu không, interceptor đòi phiên admin và agent nhận 401.
- Token:
  - Dạng `vpnd_` + 64 hex (`SecureRandomHashGenerators.generate("vpnDeviceToken", deviceId)`).
  - Lưu `AccessTokens.hashAccessToken(token)` (`sha256_` + hex) vào `vpn_device_tokens.token_hash`, tra bằng unique key `token_hash`. Token gốc chỉ trả về một lần khi cấp.
  - Header `X-Vpn-Device-Token` (`VpnConstants.HEADER_NAME_DEVICE_TOKEN`). Không dùng `Authorization: Bearer`, để không lẫn với admin token mà interceptor tự đọc.
- `VpnDeviceTokenService` (SDK, constructor thêm `ClockProxy`, admin subclass đã cập nhật):
  - `issueDeviceToken(deviceId, expirationDays)` trả `VpnIssuedDeviceTokenModel` (id, token gốc, expiredAt).
  - `getValidDeviceToken(token)` trả null khi sai tiền tố, không tìm thấy, không `ACTIVE` hoặc đã hết hạn.
  - `touchDeviceToken(model)` chỉ ghi `last_used_at` khi đã quá 60 giây kể từ lần trước (`DEVICE_TOKEN_TOUCH_INTERVAL_MILLIS`), tránh ghi DB mỗi lần poll.
  - `deactivateDeviceTokensByDeviceId(deviceId)` chuyển mọi token `ACTIVE` của thiết bị sang `INACTIVE` (dùng index `device_id, status, id`). Bước 6/12 gọi hàm này khi thu hồi thiết bị hoặc đổi token.
- `AdminVpnAgentValidator`:
  - `validateDeviceToken(token)`: không hợp lệ thì 401 `{deviceToken: invalid}`.
  - `validateAgentDevice(deviceId)`: thiết bị không tồn tại hoặc `REVOKED` thì 401 `{device: revoked}`; `DISABLED` thì 403 `{device: disabled}`; `PENDING` và `ACTIVE` đi tiếp.
- Endpoint đầu tiên `GET /vpn/api/v1/agent/me`: validator, rồi `AdminVpnAgentControllerService.getAgentDevice` (touch token), rồi decorator, rồi `toAgentDeviceResponse`. Trả `id`, `networkId`, `name`, `ipv4Address`, `status`. Agent dùng endpoint này cho lệnh `status` và để kiểm token còn sống.
- Chưa có cách cấp token cho thiết bị (bước 6), nên muốn test `/agent/me` trước bước 6 thì phải insert tay một dòng `vpn_devices` và một dòng `vpn_device_tokens` với hash của một token tự tạo.

### Bước 6 (2026-12-23): xong phần code, chưa build/test
- SDK: `VpnIpv4s` (cấp IP trống đầu tiên trong CIDR, bỏ địa chỉ mạng, broadcast và octet cuối 0/255), `VpnNetworkService.getOrCreateDefaultNetwork()` (mạng `default`, `100.64.0.0/10`, bắt lỗi trùng khi 2 request tạo cùng lúc rồi đọc lại), `VpnDeviceRegistrationService.registerDevice(model, network, tokenExpirationDays)`: đọc IP đã dùng, chọn IP trống, lưu; lỗi unique thì thử lại tối đa 5 lần, nếu là trùng `publicKey` thì 400 `{publicKey: duplicated}`, hết IP thì 400 `{network: full}`; xong thì cấp device token.
- `VpnEnrollmentKeyService.createEnrollmentKey` sinh khoá `vpne_` + 64 hex, chỉ lưu hash + 12 ký tự đầu (`key_prefix`); `useEnrollmentKey` tăng `used_count` bằng một câu UPDATE có điều kiện (`usage_type = REUSABLE OR used_count = 0`) nên khoá dùng một lần không bị dùng 2 lần khi 2 máy enroll cùng lúc. `addEnrollmentKey` cũ đã bỏ. `keyHash` không còn trong `AdminVpnEnrollmentKeyResponse`.
- Agent API: `POST /vpn/api/v1/agent/register` (đăng nhập admin, `@EzyFeature("vpn_management")`, controller riêng `AdminApiVpnAgentRegisterController`; chủ sở hữu `owner_type = ezy_admins`, `owner_id = adminId`; trạng thái PENDING khi bật "bắt buộc duyệt", ngược lại ACTIVE) và `POST /vpn/api/v1/agent/enroll` (header `X-Vpn-Enrollment-Key`, nằm trong `AUTO_PASS_URIS`; chủ sở hữu `owner_type = vpn_enrollment_keys`, `owner_id = id khoá`; tag lấy từ khoá; luôn ACTIVE). Body: `name` (trống thì lấy `hostname`), `hostname`, `os`, `agentVersion`, `publicKey` (base64 của 32 byte). Response `AdminVpnAgentRegisterResponse`: `deviceId`, `deviceToken` (chỉ trả lần này), `deviceTokenExpiredAt`, `name`, `status`, `ipv4Address`, `networkCidr`, `mtu`, `stunServers`, `pollIntervalSeconds`.
- Thiết bị: `PUT /devices/{id}` (sửa tên/tag, giữ nguyên trạng thái vì `mergeToEntity` có ghi `status`), `PUT /devices/{id}/approve` (PENDING/DISABLED -> ACTIVE), `/disable` (PENDING/ACTIVE -> DISABLED), `/revoke` (mọi trạng thái khác REVOKED -> REVOKED, rồi tắt mọi token của thiết bị). Đổi trạng thái là một câu UPDATE có điều kiện `status IN (...)`; không đổi được thì 400 `{status: invalid}`. Màn chi tiết thiết bị có form tên/tag và các nút theo trạng thái, thu hồi có hỏi xác nhận.
- Khoá đăng ký: tạo xong trả `{id, key}`; JS lưu vào `sessionStorage` rồi màn chi tiết hiện khoá một lần kèm nút sao chép, sau đó xoá khỏi `sessionStorage`. Màn chi tiết có thêm tiền tố khoá và số lần đã dùng.
- Khoá đăng ký và luật truy cập tạo với `networkId = 0` thì gán mạng mặc định (controller service).
- Bước 7 cần nhớ: mọi thay đổi ảnh hưởng tới danh sách peer (duyệt, tắt, thu hồi, sửa tag, đổi key, thêm/sửa/xoá luật) phải tăng `peer_version` của mạng; URI agent mới phải thêm vào `AdminVpnAgentUris.AUTO_PASS_URIS`.

### Bước 7 (2026-12-23): xong phần code, chưa build/test
- `peer_version`: `VpnNetworkService.increasePeerVersion(networkId)` (một câu UPDATE `peer_version + 1`, không đổi `updated_at`) và `getPeerVersion(networkId)`. Tăng khi: đăng ký/enroll thiết bị, sửa tên/tag, duyệt, tắt, thu hồi, đổi key, endpoint của thiết bị ACTIVE thay đổi, thêm/sửa/xoá luật truy cập.
- Heartbeat: `VpnDeviceEndpointService.replaceDeviceEndpoints` so khoá `type|address|port`, chỉ xoá/thêm phần khác nhau và trả `true` khi có đổi. `VpnDeviceService.touchDevice` chỉ ghi `last_seen_at` khi đã quá 30 giây (`DEVICE_LAST_SEEN_TOUCH_INTERVAL_MILLIS`). Agent chỉ được gửi `LOCAL`/`STUN`; `RELAY` để giai đoạn 2.
- `VpnPeerService.getPeers(device, offlineAfterSeconds)`: lấy luật ACTIVE của mạng (index `network_id, status, priority, id`) và thiết bị ACTIVE của mạng (index `network_id, status, id`). Một máy khác là peer khi có ít nhất một luật nối 2 máy theo một trong hai chiều (WireGuard cần cả hai bên biết nhau). `outboundPorts` = port máy này được mở tới peer, `inboundPorts` = port peer được mở tới máy này; `["*"]` nghĩa là mọi port, `[]` nghĩa là chiều đó không được phép. Agent (bước 10) phải tự chặn chiều vào theo `inboundPorts`. Luật chưa có kiểu "chặn" nên `priority` chưa ảnh hưởng kết quả.
- So khớp đích: `ALL` luôn khớp; `TAG` so với tag của thiết bị (tách dấu phẩy, bỏ khoảng trắng, không phân biệt hoa thường, `VpnAccessRules.toTagSet`); `DEVICE` so với id thiết bị dạng chuỗi.
- `online` = `last_seen_at` trong `vpn_device_offline_after_seconds`. Trạng thái online đổi không tăng `peer_version`, nên agent chỉ thấy `online` mới khi danh sách đổi vì lý do khác; giá trị này chỉ để hiển thị.
- Luật truy cập: `sourceValue`/`destinationValue` bắt buộc khi loại là `TAG`/`DEVICE`, `DEVICE` phải là id số. `ports` rỗng được lưu thành `*`; ngược lại là danh sách cổng hoặc khoảng `a-b` (1–65535), bỏ khoảng trắng khi lưu. Form có autocomplete thiết bị (chỉ bật khi loại là `DEVICE`, gửi id trong `Tên<id>`); sửa một luật cũ thì ô hiện id, chưa hiện tên.
- `GET /peers` chưa giữ kết nối (long-poll thật). Agent poll theo `pollIntervalSeconds` và gửi `version` đã biết; khi cần nối nhanh hơn thì làm long-poll async hoặc socket plugin ở giai đoạn 2.

### Bước 8 (2026-12-23): xong phần code, chưa chạy `go test`/build
- Module Go `vpn-client` (`go 1.22`, chưa có dependency ngoài): `cmd/vpn-client` (main, `login`, `logout`, `register`, `status`), `internal/ezylogin` (EzyLogin CLI login lấy từ `ezyai-agent/login.go`, token ở `ezylogin/api/v1/cli/me/token`, `device_type=EZYPLATFORM_APP`, `client_name=vpn-client@<hostname>`), `internal/config`, `internal/wgkey`, `internal/api`. Có `build.sh` (5 nền tảng, CGO tắt) và README; `tool.json` để bước 13.
- Key: `wgkey` sinh 32 byte ngẫu nhiên, clamp theo X25519, public key tính bằng `crypto/ecdh` (thư viện chuẩn), mã hoá base64 chuẩn có padding như `wg`. Test có vector của RFC 7748.
- Thư mục cấu hình theo mục 11 (hoặc `VPN_CLIENT_HOME`), thư mục 700, `config.json` và `private.key` 600, ghi qua file tạm rồi rename. Thiếu quyền thì báo chạy bằng root hoặc đặt `VPN_CLIENT_HOME`.
- `register`: dùng admin token (phải login đúng site đó và còn hạn) hoặc enrollment key (`VPN_CLIENT_ENROLLMENT_KEY`, hoặc `--enrollment-key` dù lộ trong danh sách tiến trình). Dùng lại `private.key` nếu đã có (trường hợp lần trước lỗi); `--force` sinh key mới, chỉ ghi đè `private.key` khi server nhận. Đăng ký xong thì xoá admin token khỏi máy. 401 khi dùng admin token thì xoá token và báo login lại.
- `status`: gọi `/agent/me` để cập nhật tên, IP, trạng thái; 401 là bị thu hồi/token hết hạn, 403 là bị tắt (exit 3); `--offline` chỉ in trạng thái đã lưu.
- API client: trả `*api.Error` (status + map lỗi theo field); trang HTML 200 (plugin chưa cài hoặc nhầm URL web) bị coi là lỗi.
- Bước 9 cần nhớ: `up` phải chạy bằng root, đọc `private.key` + `config.json`, thêm dependency `golang.zx2c4.com/wireguard` (kiểm tra bản yêu cầu Go nào trước khi nâng `go` trong `go.mod`).

### Bước 9 (2026-12-23): xong phần code, chưa chạy `go mod tidy`/`go test`/build
- Tool đổi tên `vpn-agent` -> `vpn-client` (thư mục `vpn/vpn-client`, module `vpn-client`, biến môi trường `VPN_CLIENT_HOME`, `VPN_CLIENT_ENROLLMENT_KEY`).
- Dependency `golang.zx2c4.com/wireguard v0.0.0-20231211153847-12269c276173` (khai báo tay trong `go.mod`, máy chưa có trong module cache): người build chạy `go mod tidy` để sinh `go.sum`. Windows cần `wintun.dll` cạnh exe (đóng gói ở bước 13).
- `internal/wg`: `Start` tạo TUN (`ezyvpn0` / `utun` / `EzyPlatform VPN`), `device.NewDevice` + `conn.NewDefaultBind`, đặt private key và cổng UDP qua UAPI (cổng bận thì để hệ điều hành chọn rồi đọc lại bằng `IpcGet`), gán IP + route bằng `ip` (Linux), `ifconfig` + `route` (macOS, địa chỉ point-to-point /32 + route cả dải), `netsh` (Windows). `ApplyPeers` chỉ gửi phần thay đổi: peer mất thì `remove=true`, peer đổi thì `update_only=true`, `endpoint` chỉ gửi khi đổi để không đè endpoint WireGuard học được khi peer đổi mạng; keepalive 25 giây.
- `internal/runner`: mỗi chu kỳ gửi heartbeat với các IP LAN (bỏ loopback, link-local, IPv6, IP trong dải VPN, tối đa 8) + cổng UDP; khi `version` khác bản đã áp thì gọi `/peers?version=` và áp. Thiết bị không ACTIVE thì gỡ hết peer và lấy lại toàn bộ khi được kích hoạt lại. 401 -> `ErrDeviceRevoked`, 403 -> `ErrDeviceDisabled`: gỡ peer, dừng `up` với exit 3. Lỗi mạng thì log và thử lại chu kỳ sau, tunnel vẫn chạy.
- Chọn endpoint cho peer: IP LAN cùng subnet với máy này, rồi `STUN`, rồi IP LAN bất kỳ; không có thì để trống (chờ peer gọi tới). IPv6 được bọc `[...]`.
- `up` chạy foreground, cần root (Unix), file `vpn-client.pid` chặn chạy 2 lần; `down` gửi SIGTERM (Windows: kill) và chờ tối đa 10 giây. `status` hiện tunnel đang chạy hay không.
- Chưa có (bước 10): STUN chung socket để báo endpoint public, thử lần lượt endpoint khi handshake không lên, lọc port theo `inboundPorts`/`outboundPorts` (cần theo dõi kết nối để gói trả lời không bị chặn). Hiện tại mọi port giữa 2 peer đều thông nếu có luật nối chúng.

### Bước 10 (2026-12-23): xong phần code, chưa chạy `go test`/build
- `internal/stun`: Binding Request/Success theo RFC 8489 (magic cookie, transaction id 12 byte, `XOR-MAPPED-ADDRESS`, dự phòng `MAPPED-ADDRESS`). Gói STUN success bắt đầu bằng `0x0101`, gói WireGuard có byte thứ 2 bằng 0, nên không bao giờ lẫn nhau; còn phải khớp transaction id đang chờ.
- `internal/wg/stunbind.go`: bọc `conn.Bind` của wireguard-go. `Open` bọc từng `ReceiveFunc` để lấy gói STUN ra khỏi lô gói trước khi WireGuard đọc; `discover` gửi Binding Request bằng `Bind.Send` trên chính socket WireGuard (NAT ánh xạ đúng cổng peer sẽ gọi vào), chờ 2 giây mỗi server, thử lần lượt `stunServers` (chỉ IPv4).
- Runner: mỗi chu kỳ hỏi STUN (tối đa 5 giây) rồi gửi heartbeat kèm endpoint `STUN`; STUN lỗi thì vẫn heartbeat với IP LAN, log lỗi một lần cho tới khi đổi.
- Thử endpoint: mỗi peer có danh sách ứng viên theo thứ tự LAN cùng subnet, `STUN`, LAN khác. Nếu handshake gần nhất (đọc `last_handshake_time_sec` từ `IpcGet`) cũ hơn 3 phút hoặc chưa có, và ứng viên hiện tại đã thử đủ 20 giây, thì chuyển ứng viên kế tiếp (vòng lại đầu). Danh sách ứng viên của peer đổi thì bắt đầu lại từ đầu. Peer đang có handshake thì giữ nguyên, kể cả endpoint WireGuard tự học khi peer đổi mạng.
- Lọc port chiều vào (`internal/filter`, `internal/wg/filtertun.go` bọc `tun.Device`): gói từ peer vào máy chỉ qua khi (1) peer có `inboundPorts` `*`, (2) TCP/UDP tới cổng nằm trong `inboundPorts` của peer đó, (3) là gói trả lời của kết nối do máy này mở (bảng theo dõi kết nối ghi ở chiều ra: TCP 2 giờ, UDP 3 phút, ICMP 30 giây, tối đa 65536 mục), hoặc (4) ping khi peer có ít nhất một cổng vào. Nguồn không phải peer, IPv6, mảnh IP không phải mảnh đầu (khi không phải `*`) đều bị bỏ. `outboundPorts` không chặn ở máy gửi; bên nhận tự chặn.
- Hạn chế: 2 máy cùng sau NAT đối xứng (một số mạng 4G, công ty) chưa nối được, cần relay giai đoạn 2. `stunServers`, `mtu`, `pollIntervalSeconds` chỉ lấy lúc `register`; đổi trong settings thì máy cũ chưa nhận (bước 12 nên cho heartbeat trả về các giá trị này).

### Bước 11 (2026-12-23): xong phần code, chưa chạy `go test`/build
- `install-service [--no-start]` / `uninstall-service` (cần root/administrator, máy phải `register` trước). Chép binary đang chạy tới `/usr/local/bin/vpn-client` (Linux, macOS) hoặc `%ProgramFiles%\EzyPlatform VPN\vpn-client.exe` + `wintun.dll` (Windows), để service không hỏng khi xoá thư mục tải về; chạy lại `install-service` với bản mới là nâng cấp (gỡ service cũ, chép, cài lại). `up` đang chạy tay thì báo `down` trước.
- Linux: unit `/etc/systemd/system/ezyplatform-vpn.service`, `ExecStart="..." up --service`, `After/Wants=network-online.target`, `Restart=on-failure`, `RestartSec=5`, `RestartPreventExitStatus=2 3`, `Environment="VPN_CLIENT_HOME=..."` khi có biến này; `systemctl daemon-reload` + `enable [--now]`. Không có systemd thì báo lỗi.
- macOS: `/Library/LaunchDaemons/org.youngmonkeys.ezyplatform-vpn.plist`, `RunAtLoad`, `KeepAlive.SuccessfulExit=false` (chỉ chạy lại khi thoát lỗi), `ThrottleInterval` 10, log `/var/log/ezyplatform-vpn.log`; `launchctl enable` + `bootstrap system`, gỡ bằng `bootout`.
- Windows: service `EzyPlatformVPN` qua `golang.org/x/sys/windows/svc/mgr` (tự động khởi động, khởi động lại sau 5 giây rồi 30 giây khi lỗi), thiếu `wintun.dll` thì không cài. Khi SCM chạy `up --service`, `svc.Run` nhận Stop/Shutdown và huỷ context; log ghi vào `vpn-client.log` trong thư mục cấu hình (chưa xoay vòng log).
- `up --service`: exit 3 (chưa đăng ký, bị thu hồi, bị tắt) đổi thành 0 để service không khởi động lại liên tục; muốn chạy lại thì `register --force` rồi `install-service`.
- `status` hiện service đã cài chưa và chỗ xem log. `golang.org/x/sys` thành dependency trực tiếp: `go mod tidy` sẽ thêm vào `go.mod`.
- Test: nội dung unit systemd (quote đường dẫn, `%` thành `%%`, không có `Environment` khi không đặt home) và plist launchd (escape XML, `SuccessfulExit=false`).

### Bước 12 (2026-12-23): xong phần code, chưa build/test

- Không làm job đánh dấu offline: `online` được tính lúc đọc từ `last_seen_at` và setting `vpn_device_offline_after_seconds` (`VpnDeviceService.isDeviceOnline`). `AdminVpnDeviceResponse` có thêm `online`, màn danh sách và chi tiết thiết bị hiện badge Trực tuyến/Ngoại tuyến (key `online`/`offline` chỉ thêm vào `messages_vi`, bản en lấy từ tên key; danh sách gửi 2 key này qua `VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS`).
- `POST /vpn/api/v1/agent/token/renew` (đã thêm vào `AUTO_PASS_URIS`): `VpnDeviceTokenService.renewDeviceToken` cấp token mới rồi `updateExpiredAtByIdAndExpiredAtGt` rút hạn token cũ về `now + DEVICE_TOKEN_RENEW_GRACE_HOURS` (24 giờ), để client chưa kịp lưu token mới vẫn chạy được. Server chưa giới hạn số lần gia hạn.
- Heartbeat trả thêm `mtu`, `stunServers`, `pollIntervalSeconds`, `deviceTokenExpiredAt` (lấy từ token đang dùng). `/agent/me` trả thêm `publicKey` để client khôi phục khi đổi key dở dang.
- Client runner: gia hạn khi thời gian còn lại của token ≤ 1/3 vòng đời (`tokenIssuedAt` mới lưu trong `config.json`; config cũ không có thì dùng ngưỡng 30 ngày), lỗi thì đợi 1 giờ mới thử lại và giữ token cũ. Settings mới từ heartbeat được áp ngay (chu kỳ poll, STUN) và lưu vào config; MTU chỉ có hiệu lực sau khi khởi động lại. Vòng lặp `Run` dùng timer mỗi lượt để nhận chu kỳ mới.
- `vpn-client rotate-key`: nếu `up` đang chạy thì ghi file `rotate-key.request`, runner lấy nó ở lượt sync sau rồi đổi key và `IpcSet private_key` trên tunnel đang chạy. Nếu không chạy thì đổi trực tiếp. Gói `internal/keyrotation`: sinh key, lưu `private.key.new`, `PUT /agent/key`, đổi tên thành `private.key`. `up` gọi `Recover` sau khi giữ file pid: còn `private.key.new` thì hỏi `/agent/me`, site đã có key đó thì dùng, không thì xoá.
- Hạn chế: nếu lúc `up` khởi động không gọi được site mà site đã nhận key mới, client vẫn dùng key cũ tới lần khởi động sau (peer không handshake được). Lưu config hỏng sau khi gia hạn thì sau 24 giờ token cũ hết hạn, phải `register --force`.
- Test mới: `internal/keyrotation` (đổi key thành công, site từ chối, khôi phục 2 trường hợp), runner (gia hạn đúng ngưỡng, không gia hạn khi còn xa, thử lại sau 1 giờ, áp và lưu settings, đổi key trên tunnel, từ chối thì giữ key), api (`UpdateKey`, `RenewToken`), config (file yêu cầu đổi key).

### Bước 13 (2026-12-23): xong phần đóng gói, chưa build, chưa phát hành

- Chợ chỉ nhận zip gồm các binary `<name>-<version>-<os>-<arch>[.exe]` đặt phẳng cộng một `tool.json`, không nhận file khác, nên `wintun.dll` không thể đi riêng. Gói `internal/wintunfile` nhúng nguyên `wintun.dll` 0.14.1 và `LICENSE.txt` của nó (`//go:embed`, chỉ build cho Windows) rồi ghi ra cạnh `vpn-client.exe` khi `up` và `install-service` (chỉ ghi khi nội dung khác, ghi file tạm rồi đổi tên). Giấy phép Prebuilt Binaries của Wintun cho phép phân phối kèm phần mềm dùng nó qua API, không sửa file, giữ thông báo bản quyền.
- `build.sh`: version lấy từ `tool.json`, khác `main.go` thì dừng; tải `wintun-0.14.1.zip` vào `.cache/` và kiểm sha256 `07c256185d6ee3652e09fa55c0b673e2624b565e02c4b9091c79ca7d2f24ef51` (đã kiểm ngày 2026-12-23); build 6 nền tảng (thêm `windows/arm64`), xoá dll tạm, đóng `dist/vpn-client-<v>.zip` (binary + `tool.json`). Các file dll tạm và `.cache/` nằm trong `.gitignore`.
- `tool.json`: id `vpn-client`, tên hiển thị `VPN Client` (tên project trên chợ là `vpn-client`), icon `network`, `ui.mode = form`, quyền `read_files`, `network`, `run_commands`, option `--offline`, exit code 0–3, messages en/vi. Đã qua `tool_bundle.py --check-only`. `tool_json_test.go` kiểm id/version khớp `main.go` và đủ key en/vi.
- Form của app chạy tool chỉ với các option, nên `vpn-client` không có lệnh (hoặc chỉ có option) giờ chạy `status` thay vì báo lỗi. Các lệnh cần root (`register`, `up`, `install-service`...) vẫn chạy trong terminal; summary của tool nói rõ điều này.
- Plugin: `module.properties` version `0.0.1`, đóng gói theo mẫu `database-management` (`target/project/vpn-<v>.zip` sau khi build).
- Còn lại của bước 13: user build và chạy test (T0), rồi phát hành bằng `release-ezyplatform-tool` (tạo project TOOL, icon 512x512, banner 1640x720, upload, ký) và `release-ezyplatform-plugin`. Phát hành là việc ra bên ngoài, chỉ làm khi user đồng ý.

### Build lần đầu (2026-12-23): đạt sau 4 lỗi

- `VpnAccessRuleRepository`, `VpnDeviceEndpointRepository` import sai `com.tvd12.ezydata.database.annotation.EzyQuery`, đúng là `com.tvd12.ezyfox.database.annotation.EzyQuery`.
- `VpnEntityToModelConverter` (do gen-layers sinh) gọi `toTimestamp(...)` không có đối tượng: đổi thành `clock.toTimestamp(...)` (trả 0 khi null).
- `vpn-sdk` thiếu `src/test/resources/AllTests.tng.xml` (surefire báo lỗi): đã thêm, package `org.youngmonkeys.vpn.test`.
- Checkstyle: gom các overload `toEntity`/`mergeToEntity` của `VpnModelToEntityConverter` lại cạnh nhau; tách `VpnPeerService.buildPeersWithEndpoints` cho `getPeers` dưới 60 dòng.
- `go mod tidy` thêm `go.sum` và dependency gián tiếp; Go của máy là 1.27, `go.mod` vẫn khai `go 1.22`.
- 3 IT phân trang (`AdminPagination*ServiceIT`) không nằm trong suite TestNG (Tests run: 0): cần runner riêng, DB đã có 6 bảng VPN và cổng 9090 trống, làm ở T0.
