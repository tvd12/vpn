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

package org.youngmonkeys.vpn.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

import static org.youngmonkeys.vpn.constant.VpnTableNames.TABLE_NAME_DEVICE;

@Getter
@Setter
@Entity
@Table(name = TABLE_NAME_DEVICE)
@NoArgsConstructor
public class VpnDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "network_id")
    private long networkId;

    @Column(name = "owner_type")
    private String ownerType;

    @Column(name = "owner_id")
    private long ownerId;

    private String name;

    private String hostname;

    private String os;

    @Column(name = "agent_version")
    private String agentVersion;

    @Column(name = "public_key")
    private String publicKey;

    @Column(name = "ipv4_address")
    private String ipv4Address;

    @Column(name = "ipv6_address")
    private String ipv6Address;

    private String tags;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

    @Column(name = "key_updated_at")
    private LocalDateTime keyUpdatedAt;

    private String status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
