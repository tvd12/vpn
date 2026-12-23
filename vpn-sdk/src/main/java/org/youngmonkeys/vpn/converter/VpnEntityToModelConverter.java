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

package org.youngmonkeys.vpn.converter;

import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.time.ClockProxy;
import org.youngmonkeys.vpn.entity.VpnAccessRule;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.vpn.entity.VpnDeviceEndpoint;
import org.youngmonkeys.vpn.entity.VpnDeviceToken;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKey;
import org.youngmonkeys.vpn.entity.VpnNetwork;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.model.VpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;

@AllArgsConstructor
public class VpnEntityToModelConverter {

    protected final ClockProxy clock;

    public VpnNetworkModel toModel(
        VpnNetwork entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnNetworkModel.builder()
            .id(entity.getId())
            .name(entity.getName())
            .ipv4Cidr(entity.getIpv4Cidr())
            .ipv6Cidr(entity.getIpv6Cidr())
            .peerVersion(entity.getPeerVersion())
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }

    public VpnDeviceModel toModel(
        VpnDevice entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnDeviceModel.builder()
            .id(entity.getId())
            .networkId(entity.getNetworkId())
            .ownerType(entity.getOwnerType())
            .ownerId(entity.getOwnerId())
            .name(entity.getName())
            .hostname(entity.getHostname())
            .os(entity.getOs())
            .agentVersion(entity.getAgentVersion())
            .publicKey(entity.getPublicKey())
            .ipv4Address(entity.getIpv4Address())
            .ipv6Address(entity.getIpv6Address())
            .tags(entity.getTags())
            .lastSeenAt(clock.toTimestamp(entity.getLastSeenAt()))
            .keyUpdatedAt(clock.toTimestamp(entity.getKeyUpdatedAt()))
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }

    public VpnDeviceEndpointModel toModel(
        VpnDeviceEndpoint entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnDeviceEndpointModel.builder()
            .id(entity.getId())
            .deviceId(entity.getDeviceId())
            .endpointType(entity.getEndpointType())
            .address(entity.getAddress())
            .port(entity.getPort())
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }

    public VpnDeviceTokenModel toModel(
        VpnDeviceToken entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnDeviceTokenModel.builder()
            .id(entity.getId())
            .deviceId(entity.getDeviceId())
            .tokenHash(entity.getTokenHash())
            .expiredAt(clock.toTimestamp(entity.getExpiredAt()))
            .lastUsedAt(clock.toTimestamp(entity.getLastUsedAt()))
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }

    public VpnAccessRuleModel toModel(
        VpnAccessRule entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnAccessRuleModel.builder()
            .id(entity.getId())
            .networkId(entity.getNetworkId())
            .name(entity.getName())
            .sourceType(entity.getSourceType())
            .sourceValue(entity.getSourceValue())
            .destinationType(entity.getDestinationType())
            .destinationValue(entity.getDestinationValue())
            .ports(entity.getPorts())
            .priority(entity.getPriority())
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }

    public VpnEnrollmentKeyModel toModel(
        VpnEnrollmentKey entity
    ) {
        if (entity == null) {
            return null;
        }
        return VpnEnrollmentKeyModel.builder()
            .id(entity.getId())
            .networkId(entity.getNetworkId())
            .name(entity.getName())
            .keyHash(entity.getKeyHash())
            .keyPrefix(entity.getKeyPrefix())
            .usageType(entity.getUsageType())
            .tags(entity.getTags())
            .usedCount(entity.getUsedCount())
            .expiredAt(clock.toTimestamp(entity.getExpiredAt()))
            .status(entity.getStatus())
            .createdAt(clock.toTimestamp(entity.getCreatedAt()))
            .updatedAt(clock.toTimestamp(entity.getUpdatedAt()))
            .build();
    }
}
