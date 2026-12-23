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
import org.youngmonkeys.vpn.entity.VpnAccessRule;
import org.youngmonkeys.vpn.model.SaveVpnAccessRuleModel;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.repo.VpnAccessRuleRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyLists.newArrayList;

public class VpnAccessRuleService {

    private final VpnAccessRuleRepository accessRuleRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;

    public VpnAccessRuleService(
        VpnAccessRuleRepository accessRuleRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter
    ) {
        this.accessRuleRepository = accessRuleRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
    }

    public long addAccessRule(
        SaveVpnAccessRuleModel model
    ) {
        VpnAccessRule entity = modelToEntityConverter.toEntity(model);
        accessRuleRepository.save(entity);
        return entity.getId();
    }

    public void updateAccessRule(
        long accessRuleId,
        SaveVpnAccessRuleModel model
    ) {
        VpnAccessRule entity = getAccessRuleEntityByIdOrThrow(
            accessRuleId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        accessRuleRepository.save(entity);
    }

    public void deleteAccessRule(long accessRuleId) {
        accessRuleRepository.delete(accessRuleId);
    }

    public VpnAccessRuleModel getAccessRuleById(
        long accessRuleId
    ) {
        return entityToModelConverter.toModel(
            accessRuleRepository.findById(accessRuleId)
        );
    }

    public VpnAccessRuleModel getAccessRuleByIdOrThrow(
        long accessRuleId
    ) {
        return entityToModelConverter.toModel(
            getAccessRuleEntityByIdOrThrow(accessRuleId)
        );
    }

    public Map<Long, VpnAccessRuleModel> getAccessRuleMapByIds(
        Collection<Long> accessRuleIds
    ) {
        if (accessRuleIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return accessRuleRepository
            .findListByIds(accessRuleIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnAccessRuleModel::getId, Function.identity())
            );
    }

    private VpnAccessRule getAccessRuleEntityByIdOrThrow(
        long accessRuleId
    ) {
        VpnAccessRule entity = accessRuleRepository.findById(
            accessRuleId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("accessRule");
        }
        return entity;
    }

    public List<VpnAccessRuleModel> getAccessRulesByNetworkIdAndStatus(
        long networkId,
        String status
    ) {
        return newArrayList(
            accessRuleRepository.findByNetworkIdAndStatus(networkId, status),
            entityToModelConverter::toModel
        );
    }
}
