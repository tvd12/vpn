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
import org.youngmonkeys.vpn.model.SaveVpnAccessRuleModel;
import org.youngmonkeys.vpn.model.SaveVpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.SaveVpnDeviceModel;
import org.youngmonkeys.vpn.model.SaveVpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.SaveVpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.SaveVpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnRegisterDeviceModel;

@AllArgsConstructor
public class VpnModelToEntityConverter {

    protected final ClockProxy clock;

    public VpnNetwork toEntity(
        SaveVpnNetworkModel model
    ) {
        VpnNetwork entity = new VpnNetwork();
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public VpnDevice toEntity(
        SaveVpnDeviceModel model
    ) {
        VpnDevice entity = new VpnDevice();
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public VpnDeviceEndpoint toEntity(
        SaveVpnDeviceEndpointModel model
    ) {
        VpnDeviceEndpoint entity = new VpnDeviceEndpoint();
        entity.setDeviceId(model.getDeviceId());
        entity.setEndpointType(model.getEndpointType());
        entity.setAddress(model.getAddress());
        entity.setPort(model.getPort());
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public VpnDeviceToken toEntity(
        SaveVpnDeviceTokenModel model
    ) {
        VpnDeviceToken entity = new VpnDeviceToken();
        entity.setDeviceId(model.getDeviceId());
        entity.setTokenHash(model.getTokenHash());
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public VpnAccessRule toEntity(
        SaveVpnAccessRuleModel model
    ) {
        VpnAccessRule entity = new VpnAccessRule();
        entity.setNetworkId(model.getNetworkId());
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public VpnEnrollmentKey toEntity(
        SaveVpnEnrollmentKeyModel model,
        String keyHash,
        String keyPrefix
    ) {
        VpnEnrollmentKey entity = new VpnEnrollmentKey();
        entity.setNetworkId(model.getNetworkId());
        entity.setKeyHash(keyHash);
        entity.setKeyPrefix(keyPrefix);
        mergeToEntity(model, entity);
        entity.setCreatedAt(entity.getUpdatedAt());
        return entity;
    }

    public void mergeToEntity(
        SaveVpnNetworkModel model,
        VpnNetwork entity
    ) {
        entity.setName(model.getName());
        entity.setIpv4Cidr(model.getIpv4Cidr());
        entity.setIpv6Cidr(model.getIpv6Cidr());
        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public void mergeToEntity(
        SaveVpnDeviceModel model,
        VpnDevice entity
    ) {
        entity.setName(model.getName());
        entity.setTags(model.getTags());
        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public void mergeToEntity(
        SaveVpnDeviceEndpointModel model,
        VpnDeviceEndpoint entity
    ) {

        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public void mergeToEntity(
        SaveVpnDeviceTokenModel model,
        VpnDeviceToken entity
    ) {
        entity.setExpiredAt(clock.toLocalDateTime(model.getExpiredAt()));
        entity.setLastUsedAt(clock.toLocalDateTimeOrNull(model.getLastUsedAt()));
        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public void mergeToEntity(
        SaveVpnAccessRuleModel model,
        VpnAccessRule entity
    ) {
        entity.setName(model.getName());
        entity.setSourceType(model.getSourceType());
        entity.setSourceValue(model.getSourceValue());
        entity.setDestinationType(model.getDestinationType());
        entity.setDestinationValue(model.getDestinationValue());
        entity.setPorts(model.getPorts());
        entity.setPriority(model.getPriority());
        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public void mergeToEntity(
        SaveVpnEnrollmentKeyModel model,
        VpnEnrollmentKey entity
    ) {
        entity.setName(model.getName());
        entity.setUsageType(model.getUsageType());
        entity.setTags(model.getTags());
        entity.setExpiredAt(clock.toLocalDateTimeOrNull(model.getExpiredAt()));
        entity.setStatus(model.getStatus());
        entity.setUpdatedAt(clock.nowDateTime());
    }

    public VpnDevice toDeviceEntity(
        VpnRegisterDeviceModel model,
        long networkId,
        String ipv4Address
    ) {
        VpnDevice entity = new VpnDevice();
        entity.setNetworkId(networkId);
        entity.setOwnerType(model.getOwnerType());
        entity.setOwnerId(model.getOwnerId());
        entity.setName(model.getName());
        entity.setHostname(model.getHostname());
        entity.setOs(model.getOs());
        entity.setAgentVersion(model.getAgentVersion());
        entity.setPublicKey(model.getPublicKey());
        entity.setIpv4Address(ipv4Address);
        entity.setTags(model.getTags());
        entity.setStatus(model.getStatus());
        entity.setKeyUpdatedAt(clock.nowDateTime());
        entity.setUpdatedAt(entity.getKeyUpdatedAt());
        entity.setCreatedAt(entity.getKeyUpdatedAt());
        return entity;
    }
}
