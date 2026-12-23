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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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

    public boolean replaceDeviceEndpoints(
        long deviceId,
        List<SaveVpnDeviceEndpointModel> endpoints
    ) {
        List<VpnDeviceEndpoint> existedEntities = deviceEndpointRepository
            .findByDeviceId(deviceId);
        Map<String, VpnDeviceEndpoint> existedByKey = new HashMap<>();
        for (VpnDeviceEndpoint entity : existedEntities) {
            existedByKey.put(
                toEndpointKey(
                    entity.getEndpointType(),
                    entity.getAddress(),
                    entity.getPort()
                ),
                entity
            );
        }
        Map<String, SaveVpnDeviceEndpointModel> newByKey = new LinkedHashMap<>();
        for (SaveVpnDeviceEndpointModel model : endpoints) {
            newByKey.put(
                toEndpointKey(
                    model.getEndpointType(),
                    model.getAddress(),
                    model.getPort()
                ),
                model
            );
        }
        List<Long> removedIds = existedByKey.entrySet()
            .stream()
            .filter(it -> !newByKey.containsKey(it.getKey()))
            .map(it -> it.getValue().getId())
            .collect(Collectors.toList());
        List<VpnDeviceEndpoint> addedEntities = newByKey.entrySet()
            .stream()
            .filter(it -> !existedByKey.containsKey(it.getKey()))
            .map(it -> modelToEntityConverter.toEntity(it.getValue()))
            .collect(Collectors.toList());
        if (!removedIds.isEmpty()) {
            deviceEndpointRepository.deleteByIds(removedIds);
        }
        if (!addedEntities.isEmpty()) {
            deviceEndpointRepository.save(addedEntities);
        }
        return !removedIds.isEmpty() || !addedEntities.isEmpty();
    }

    public Map<Long, List<VpnDeviceEndpointModel>> getDeviceEndpointsMapByDeviceIds(
        Collection<Long> deviceIds
    ) {
        if (deviceIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return deviceEndpointRepository.findByDeviceIdIn(deviceIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(Collectors.groupingBy(VpnDeviceEndpointModel::getDeviceId));
    }

    private static String toEndpointKey(
        String endpointType,
        String address,
        long port
    ) {
        return endpointType + "|" + address + "|" + port;
    }
}
