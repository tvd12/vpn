/*
 * Copyright 2026 youngmonkeys.org
 * 
 * Licensed under the ezyplatform, Version 1.0.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     https://youngmonkeys.org/licenses/ezyplatform-1.0.0.txt
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
*/

package org.youngmonkeys.vpn.admin.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AdminVpnDeviceResponse {
    private long id;
    private long networkId;
    private String ownerType;
    private long ownerId;
    private String name;
    private String hostname;
    private String os;
    private String agentVersion;
    private String publicKey;
    private String ipv4Address;
    private String ipv6Address;
    private String tags;
    private long lastSeenAt;
    private boolean online;
    private long keyUpdatedAt;
    private String status;
    private long createdAt;
    private long updatedAt;
}
