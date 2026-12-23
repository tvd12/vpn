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

package org.youngmonkeys.vpn.service;

import org.youngmonkeys.ezyplatform.exception.BadRequestException;
import org.youngmonkeys.vpn.converter.VpnEntityToModelConverter;
import org.youngmonkeys.vpn.converter.VpnModelToEntityConverter;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.vpn.model.VpnIssuedDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnRegisterDeviceModel;
import org.youngmonkeys.vpn.model.VpnRegisteredDeviceModel;
import org.youngmonkeys.vpn.repo.VpnDeviceRepository;

import java.util.Set;

import static java.util.Collections.singletonMap;
import static org.youngmonkeys.vpn.constant.VpnConstants.MAX_IP_ALLOCATION_ATTEMPTS;
import static org.youngmonkeys.vpn.util.VpnIpv4s.findFirstFreeAddress;

public class VpnDeviceRegistrationService {

    private final VpnDeviceRepository deviceRepository;
    private final VpnDeviceService deviceService;
    private final VpnDeviceTokenService deviceTokenService;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;

    public VpnDeviceRegistrationService(
        VpnDeviceRepository deviceRepository,
        VpnDeviceService deviceService,
        VpnDeviceTokenService deviceTokenService,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter
    ) {
        this.deviceRepository = deviceRepository;
        this.deviceService = deviceService;
        this.deviceTokenService = deviceTokenService;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
    }

    public VpnRegisteredDeviceModel registerDevice(
        VpnRegisterDeviceModel model,
        VpnNetworkModel network,
        int tokenExpirationDays
    ) {
        VpnDevice entity = saveDeviceWithFreeAddress(model, network);
        VpnIssuedDeviceTokenModel deviceToken = deviceTokenService
            .issueDeviceToken(entity.getId(), tokenExpirationDays);
        return VpnRegisteredDeviceModel.builder()
            .device(entityToModelConverter.toModel(entity))
            .deviceToken(deviceToken)
            .build();
    }

    private VpnDevice saveDeviceWithFreeAddress(
        VpnRegisterDeviceModel model,
        VpnNetworkModel network
    ) {
        RuntimeException lastError = null;
        for (int i = 0; i < MAX_IP_ALLOCATION_ATTEMPTS; ++i) {
            Set<String> usedAddresses = deviceService
                .getIpv4AddressesByNetworkId(network.getId());
            String address = findFirstFreeAddress(
                network.getIpv4Cidr(),
                usedAddresses
            );
            if (address == null) {
                throw new BadRequestException(
                    singletonMap("network", "full")
                );
            }
            VpnDevice entity = modelToEntityConverter.toDeviceEntity(
                model,
                network.getId(),
                address
            );
            try {
                deviceRepository.save(entity);
                return entity;
            } catch (RuntimeException e) {
                if (deviceService.getDeviceByPublicKey(model.getPublicKey()) != null) {
                    throw new BadRequestException(
                        singletonMap("publicKey", "duplicated")
                    );
                }
                lastError = e;
            }
        }
        throw lastError;
    }
}
