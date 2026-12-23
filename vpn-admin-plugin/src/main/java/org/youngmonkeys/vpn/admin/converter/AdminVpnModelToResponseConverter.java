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

package org.youngmonkeys.vpn.admin.converter;

import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.time.ClockProxy;
import org.youngmonkeys.vpn.admin.response.AdminVpnAccessRuleResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentDeviceResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentEndpointResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentHeartbeatResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentPeerResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentPeersResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentRegisterResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentTokenResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnCreatedEnrollmentKeyResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceEndpointResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnEnrollmentKeyResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnNetworkResponse;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.model.VpnCreatedEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnIssuedDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnPeerModel;
import org.youngmonkeys.vpn.model.VpnRegisteredDeviceModel;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@EzySingleton
@AllArgsConstructor
public class AdminVpnModelToResponseConverter {

    private final ClockProxy clock;

    public AdminVpnNetworkResponse toNetworkResponse(
        VpnNetworkModel model
    ) {
        return AdminVpnNetworkResponse.builder()
            .id(model.getId())
            .name(model.getName())
            .ipv4Cidr(model.getIpv4Cidr())
            .ipv6Cidr(model.getIpv6Cidr())
            .peerVersion(model.getPeerVersion())
            .status(model.getStatus())
            .createdAt(model.getCreatedAt())
            .updatedAt(model.getUpdatedAt())
            .build();
    }

    public AdminVpnDeviceResponse toDeviceResponse(
        VpnDeviceModel model,
        boolean online
    ) {
        return AdminVpnDeviceResponse.builder()
            .id(model.getId())
            .networkId(model.getNetworkId())
            .ownerType(model.getOwnerType())
            .ownerId(model.getOwnerId())
            .name(model.getName())
            .hostname(model.getHostname())
            .os(model.getOs())
            .agentVersion(model.getAgentVersion())
            .publicKey(model.getPublicKey())
            .ipv4Address(model.getIpv4Address())
            .ipv6Address(model.getIpv6Address())
            .tags(model.getTags())
            .lastSeenAt(model.getLastSeenAt())
            .online(online)
            .keyUpdatedAt(model.getKeyUpdatedAt())
            .status(model.getStatus())
            .createdAt(model.getCreatedAt())
            .updatedAt(model.getUpdatedAt())
            .build();
    }

    public AdminVpnDeviceEndpointResponse toDeviceEndpointResponse(
        VpnDeviceEndpointModel model
    ) {
        return AdminVpnDeviceEndpointResponse.builder()
            .id(model.getId())
            .deviceId(model.getDeviceId())
            .endpointType(model.getEndpointType())
            .address(model.getAddress())
            .port(model.getPort())
            .status(model.getStatus())
            .createdAt(model.getCreatedAt())
            .updatedAt(model.getUpdatedAt())
            .build();
    }

    public AdminVpnAccessRuleResponse toAccessRuleResponse(
        VpnAccessRuleModel model
    ) {
        return AdminVpnAccessRuleResponse.builder()
            .id(model.getId())
            .networkId(model.getNetworkId())
            .name(model.getName())
            .sourceType(model.getSourceType())
            .sourceValue(model.getSourceValue())
            .destinationType(model.getDestinationType())
            .destinationValue(model.getDestinationValue())
            .ports(model.getPorts())
            .priority(model.getPriority())
            .status(model.getStatus())
            .createdAt(model.getCreatedAt())
            .updatedAt(model.getUpdatedAt())
            .build();
    }

    public AdminVpnEnrollmentKeyResponse toEnrollmentKeyResponse(
        VpnEnrollmentKeyModel model
    ) {
        return AdminVpnEnrollmentKeyResponse.builder()
            .id(model.getId())
            .networkId(model.getNetworkId())
            .name(model.getName())
            .keyPrefix(model.getKeyPrefix())
            .usageType(model.getUsageType())
            .tags(model.getTags())
            .usedCount(model.getUsedCount())
            .expiredAt(model.getExpiredAt())
            .status(model.getStatus())
            .createdAt(model.getCreatedAt())
            .updatedAt(model.getUpdatedAt())
            .build();
    }

    public AdminVpnAgentDeviceResponse toAgentDeviceResponse(
        VpnDeviceModel model
    ) {
        return AdminVpnAgentDeviceResponse.builder()
            .id(model.getId())
            .networkId(model.getNetworkId())
            .name(model.getName())
            .ipv4Address(model.getIpv4Address())
            .publicKey(model.getPublicKey())
            .status(model.getStatus())
            .build();
    }

    public AdminVpnAgentRegisterResponse toAgentRegisterResponse(
        VpnRegisteredDeviceModel registeredDevice,
        VpnNetworkModel network,
        int mtu,
        List<String> stunServers,
        int pollIntervalSeconds
    ) {
        VpnDeviceModel device = registeredDevice.getDevice();
        return AdminVpnAgentRegisterResponse.builder()
            .deviceId(device.getId())
            .deviceToken(registeredDevice.getDeviceToken().getToken())
            .deviceTokenExpiredAt(registeredDevice.getDeviceToken().getExpiredAt())
            .name(device.getName())
            .status(device.getStatus())
            .ipv4Address(device.getIpv4Address())
            .networkCidr(network.getIpv4Cidr())
            .mtu(mtu)
            .stunServers(stunServers)
            .pollIntervalSeconds(pollIntervalSeconds)
            .build();
    }

    public AdminVpnCreatedEnrollmentKeyResponse toCreatedEnrollmentKeyResponse(
        VpnCreatedEnrollmentKeyModel model
    ) {
        return AdminVpnCreatedEnrollmentKeyResponse.builder()
            .id(model.getEnrollmentKeyId())
            .key(model.getKey())
            .build();
    }

    public AdminVpnAgentHeartbeatResponse toAgentHeartbeatResponse(
        VpnDeviceModel device,
        VpnDeviceTokenModel deviceToken,
        long version,
        int mtu,
        List<String> stunServers,
        int pollIntervalSeconds
    ) {
        return AdminVpnAgentHeartbeatResponse.builder()
            .status(device.getStatus())
            .version(version)
            .mtu(mtu)
            .stunServers(stunServers)
            .pollIntervalSeconds(pollIntervalSeconds)
            .deviceTokenExpiredAt(deviceToken.getExpiredAt())
            .build();
    }

    public AdminVpnAgentTokenResponse toAgentTokenResponse(
        VpnIssuedDeviceTokenModel issuedToken
    ) {
        return AdminVpnAgentTokenResponse.builder()
            .deviceToken(issuedToken.getToken())
            .deviceTokenExpiredAt(issuedToken.getExpiredAt())
            .build();
    }

    public AdminVpnAgentPeersResponse toAgentPeersResponse(
        long version,
        boolean changed,
        List<VpnPeerModel> peers
    ) {
        return AdminVpnAgentPeersResponse.builder()
            .version(version)
            .changed(changed)
            .peers(
                peers.stream()
                    .map(this::toAgentPeerResponse)
                    .collect(Collectors.toList())
            )
            .build();
    }

    public AdminVpnAgentPeerResponse toAgentPeerResponse(VpnPeerModel peer) {
        VpnDeviceModel device = peer.getDevice();
        return AdminVpnAgentPeerResponse.builder()
            .deviceId(device.getId())
            .name(device.getName())
            .publicKey(device.getPublicKey())
            .ipv4Address(device.getIpv4Address())
            .allowedIps(Collections.singletonList(device.getIpv4Address() + "/32"))
            .endpoints(
                peer.getEndpoints()
                    .stream()
                    .map(this::toAgentEndpointResponse)
                    .collect(Collectors.toList())
            )
            .online(peer.isOnline())
            .outboundPorts(peer.getOutboundPorts())
            .inboundPorts(peer.getInboundPorts())
            .build();
    }

    public AdminVpnAgentEndpointResponse toAgentEndpointResponse(
        VpnDeviceEndpointModel model
    ) {
        return AdminVpnAgentEndpointResponse.builder()
            .endpointType(model.getEndpointType())
            .address(model.getAddress())
            .port(model.getPort())
            .build();
    }
}
