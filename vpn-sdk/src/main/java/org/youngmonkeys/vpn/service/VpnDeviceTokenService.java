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

import org.youngmonkeys.ezyplatform.exception.ResourceNotFoundException;
import org.youngmonkeys.vpn.converter.VpnEntityToModelConverter;
import org.youngmonkeys.vpn.converter.VpnModelToEntityConverter;
import org.youngmonkeys.vpn.entity.VpnDeviceToken;
import org.youngmonkeys.vpn.model.SaveVpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.repo.VpnDeviceTokenRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class VpnDeviceTokenService {

    private final VpnDeviceTokenRepository deviceTokenRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;

    public VpnDeviceTokenService(
        VpnDeviceTokenRepository deviceTokenRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter
    ) {
        this.deviceTokenRepository = deviceTokenRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
    }

    public long addDeviceToken(
        SaveVpnDeviceTokenModel model
    ) {
        VpnDeviceToken entity = modelToEntityConverter.toEntity(model);
        deviceTokenRepository.save(entity);
        return entity.getId();
    }

    public void updateDeviceToken(
        long deviceTokenId,
        SaveVpnDeviceTokenModel model
    ) {
        VpnDeviceToken entity = getDeviceTokenEntityByIdOrThrow(
            deviceTokenId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        deviceTokenRepository.save(entity);
    }

    public void deleteDeviceToken(long deviceTokenId) {
        deviceTokenRepository.delete(deviceTokenId);
    }

    public VpnDeviceTokenModel getDeviceTokenById(
        long deviceTokenId
    ) {
        return entityToModelConverter.toModel(
            deviceTokenRepository.findById(deviceTokenId)
        );
    }

    public VpnDeviceTokenModel getDeviceTokenByIdOrThrow(
        long deviceTokenId
    ) {
        return entityToModelConverter.toModel(
            getDeviceTokenEntityByIdOrThrow(deviceTokenId)
        );
    }

    public Map<Long, VpnDeviceTokenModel> getDeviceTokenMapByIds(
        Collection<Long> deviceTokenIds
    ) {
        if (deviceTokenIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return deviceTokenRepository
            .findListByIds(deviceTokenIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnDeviceTokenModel::getId, Function.identity())
            );
    }

    private VpnDeviceToken getDeviceTokenEntityByIdOrThrow(
        long deviceTokenId
    ) {
        VpnDeviceToken entity = deviceTokenRepository.findById(
            deviceTokenId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("deviceToken");
        }
        return entity;
    }
}
