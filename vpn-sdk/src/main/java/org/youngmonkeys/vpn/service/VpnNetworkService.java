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
import org.youngmonkeys.vpn.entity.VpnNetwork;
import org.youngmonkeys.vpn.entity.VpnNetworkStatus;
import org.youngmonkeys.vpn.model.SaveVpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;
import org.youngmonkeys.vpn.repo.VpnNetworkRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.youngmonkeys.vpn.constant.VpnConstants.DEFAULT_NETWORK_IPV4_CIDR;
import static org.youngmonkeys.vpn.constant.VpnConstants.DEFAULT_NETWORK_NAME;

public class VpnNetworkService {

    private final VpnNetworkRepository networkRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;

    public VpnNetworkService(
        VpnNetworkRepository networkRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter
    ) {
        this.networkRepository = networkRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
    }

    public long addNetwork(
        SaveVpnNetworkModel model
    ) {
        VpnNetwork entity = modelToEntityConverter.toEntity(model);
        networkRepository.save(entity);
        return entity.getId();
    }

    public void updateNetwork(
        long networkId,
        SaveVpnNetworkModel model
    ) {
        VpnNetwork entity = getNetworkEntityByIdOrThrow(
            networkId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        networkRepository.save(entity);
    }

    public void deleteNetwork(long networkId) {
        networkRepository.delete(networkId);
    }

    public VpnNetworkModel getNetworkById(
        long networkId
    ) {
        return entityToModelConverter.toModel(
            networkRepository.findById(networkId)
        );
    }

    public VpnNetworkModel getNetworkByIdOrThrow(
        long networkId
    ) {
        return entityToModelConverter.toModel(
            getNetworkEntityByIdOrThrow(networkId)
        );
    }

    public Map<Long, VpnNetworkModel> getNetworkMapByIds(
        Collection<Long> networkIds
    ) {
        if (networkIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return networkRepository
            .findListByIds(networkIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnNetworkModel::getId, Function.identity())
            );
    }

    private VpnNetwork getNetworkEntityByIdOrThrow(
        long networkId
    ) {
        VpnNetwork entity = networkRepository.findById(
            networkId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("network");
        }
        return entity;
    }

    public VpnNetworkModel getOrCreateDefaultNetwork() {
        VpnNetwork entity = networkRepository.findByName(DEFAULT_NETWORK_NAME);
        if (entity == null) {
            try {
                addNetwork(
                    SaveVpnNetworkModel.builder()
                        .name(DEFAULT_NETWORK_NAME)
                        .ipv4Cidr(DEFAULT_NETWORK_IPV4_CIDR)
                        .status(VpnNetworkStatus.ACTIVE.toString())
                        .build()
                );
            } catch (Exception e) {
                if (networkRepository.findByName(DEFAULT_NETWORK_NAME) == null) {
                    throw e;
                }
            }
            entity = networkRepository.findByName(DEFAULT_NETWORK_NAME);
        }
        return entityToModelConverter.toModel(entity);
    }

    public void increasePeerVersion(long networkId) {
        networkRepository.updatePeerVersionIncrementById(networkId);
    }

    public long getPeerVersion(long networkId) {
        VpnNetwork entity = networkRepository.findById(networkId);
        return entity != null ? entity.getPeerVersion() : 0L;
    }
}
