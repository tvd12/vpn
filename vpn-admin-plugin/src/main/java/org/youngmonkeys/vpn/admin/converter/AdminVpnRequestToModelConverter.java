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
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnAccessRuleRequest;
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnDeviceRequest;
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnEnrollmentKeyRequest;
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnNetworkRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentHeartbeatRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentRegisterRequest;
import org.youngmonkeys.vpn.entity.VpnAccessRuleStatus;
import org.youngmonkeys.vpn.entity.VpnDeviceEndpointStatus;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyStatus;
import org.youngmonkeys.vpn.entity.VpnNetworkStatus;
import org.youngmonkeys.vpn.model.SaveVpnAccessRuleModel;
import org.youngmonkeys.vpn.model.SaveVpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.SaveVpnDeviceModel;
import org.youngmonkeys.vpn.model.SaveVpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.SaveVpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnRegisterDeviceModel;

import java.util.List;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.ezyplatform.util.StringConverters.toNotNull;
import static org.youngmonkeys.ezyplatform.util.StringConverters.trimOrNull;
import static org.youngmonkeys.vpn.constant.VpnConstants.ALL_PORTS;

@EzySingleton
@AllArgsConstructor
public class AdminVpnRequestToModelConverter {

    private final ClockProxy clock;

    public SaveVpnNetworkModel toSaveNetworkModel(
        AdminSaveVpnNetworkRequest request
    ) {
        return SaveVpnNetworkModel.builder()
            .name(trimOrNull(request.getName()))
            .ipv4Cidr(trimOrNull(request.getIpv4Cidr()))
            .ipv6Cidr(trimOrNull(request.getIpv6Cidr()))
            .status(
                isBlank(request.getStatus())
                    ? VpnNetworkStatus.ACTIVE.toString()
                    : request.getStatus().trim()
            )
            .build();
    }

    public SaveVpnDeviceModel toSaveDeviceModel(
        AdminSaveVpnDeviceRequest request
    ) {
        return SaveVpnDeviceModel.builder()
            .name(trimOrNull(request.getName()))
            .tags(trimOrNull(request.getTags()))
            .status(
                isBlank(request.getStatus())
                    ? VpnDeviceStatus.PENDING.toString()
                    : request.getStatus().trim()
            )
            .build();
    }

    public SaveVpnAccessRuleModel toSaveAccessRuleModel(
        AdminSaveVpnAccessRuleRequest request
    ) {
        return SaveVpnAccessRuleModel.builder()
            .networkId(request.getNetworkId())
            .name(toNotNull(trimOrNull(request.getName())))
            .sourceType(trimOrNull(request.getSourceType()))
            .sourceValue(trimOrNull(request.getSourceValue()))
            .destinationType(trimOrNull(request.getDestinationType()))
            .destinationValue(trimOrNull(request.getDestinationValue()))
            .ports(
                isBlank(request.getPorts())
                    ? ALL_PORTS
                    : request.getPorts().replace(" ", "")
            )
            .priority(request.getPriority())
            .status(
                isBlank(request.getStatus())
                    ? VpnAccessRuleStatus.ACTIVE.toString()
                    : request.getStatus().trim()
            )
            .build();
    }

    public SaveVpnEnrollmentKeyModel toSaveEnrollmentKeyModel(
        AdminSaveVpnEnrollmentKeyRequest request
    ) {
        return SaveVpnEnrollmentKeyModel.builder()
            .networkId(request.getNetworkId())
            .name(toNotNull(trimOrNull(request.getName())))
            .usageType(trimOrNull(request.getUsageType()))
            .tags(trimOrNull(request.getTags()))
            .expiredAt(request.getExpiredAt())
            .status(
                isBlank(request.getStatus())
                    ? VpnEnrollmentKeyStatus.ACTIVE.toString()
                    : request.getStatus().trim()
            )
            .build();
    }

    public VpnRegisterDeviceModel toRegisterDeviceModel(
        AdminVpnAgentRegisterRequest request
    ) {
        String hostname = trimOrNull(request.getHostname());
        String name = trimOrNull(request.getName());
        return VpnRegisterDeviceModel.builder()
            .name(name != null ? name : hostname)
            .hostname(hostname)
            .os(trimOrNull(request.getOs()))
            .agentVersion(trimOrNull(request.getAgentVersion()))
            .publicKey(trimOrNull(request.getPublicKey()))
            .build();
    }

    public List<SaveVpnDeviceEndpointModel> toSaveDeviceEndpointModels(
        long deviceId,
        AdminVpnAgentHeartbeatRequest request
    ) {
        return request.getEndpoints()
            .stream()
            .map(it -> SaveVpnDeviceEndpointModel.builder()
                .deviceId(deviceId)
                .endpointType(it.getEndpointType().trim())
                .address(it.getAddress().trim())
                .port(it.getPort())
                .status(VpnDeviceEndpointStatus.ACTIVE.toString())
                .build()
            )
            .collect(Collectors.toList());
    }
}
