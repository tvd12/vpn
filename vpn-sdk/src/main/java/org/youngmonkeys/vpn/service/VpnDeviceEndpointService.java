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
import org.youngmonkeys.vpn.entity.VpnDeviceEndpoint;
import org.youngmonkeys.vpn.model.SaveVpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.VpnDeviceEndpointModel;
import org.youngmonkeys.vpn.repo.VpnDeviceEndpointRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class VpnDeviceEndpointService {

    private final VpnDeviceEndpointRepository deviceEndpointRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;

    public VpnDeviceEndpointService(
        VpnDeviceEndpointRepository deviceEndpointRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter
    ) {
        this.deviceEndpointRepository = deviceEndpointRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
    }

    public long addDeviceEndpoint(
        SaveVpnDeviceEndpointModel model
    ) {
        VpnDeviceEndpoint entity = modelToEntityConverter.toEntity(model);
        deviceEndpointRepository.save(entity);
        return entity.getId();
    }

    public void updateDeviceEndpoint(
        long deviceEndpointId,
        SaveVpnDeviceEndpointModel model
    ) {
        VpnDeviceEndpoint entity = getDeviceEndpointEntityByIdOrThrow(
            deviceEndpointId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        deviceEndpointRepository.save(entity);
    }

    public void deleteDeviceEndpoint(long deviceEndpointId) {
        deviceEndpointRepository.delete(deviceEndpointId);
    }

    public VpnDeviceEndpointModel getDeviceEndpointById(
        long deviceEndpointId
    ) {
        return entityToModelConverter.toModel(
            deviceEndpointRepository.findById(deviceEndpointId)
        );
    }

    public VpnDeviceEndpointModel getDeviceEndpointByIdOrThrow(
        long deviceEndpointId
    ) {
        return entityToModelConverter.toModel(
            getDeviceEndpointEntityByIdOrThrow(deviceEndpointId)
        );
    }

    public Map<Long, VpnDeviceEndpointModel> getDeviceEndpointMapByIds(
        Collection<Long> deviceEndpointIds
    ) {
        if (deviceEndpointIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return deviceEndpointRepository
            .findListByIds(deviceEndpointIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnDeviceEndpointModel::getId, Function.identity())
            );
    }

    private VpnDeviceEndpoint getDeviceEndpointEntityByIdOrThrow(
        long deviceEndpointId
    ) {
        VpnDeviceEndpoint entity = deviceEndpointRepository.findById(
            deviceEndpointId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("deviceEndpoint");
        }
        return entity;
    }
}
