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
import org.youngmonkeys.ezyplatform.time.ClockProxy;
import org.youngmonkeys.vpn.converter.VpnEntityToModelConverter;
import org.youngmonkeys.vpn.converter.VpnModelToEntityConverter;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKey;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyStatus;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyUsageType;
import org.youngmonkeys.vpn.model.SaveVpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnCreatedEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.repo.VpnEnrollmentKeyRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.ezyplatform.util.AccessTokens.hashAccessToken;
import static org.youngmonkeys.ezyplatform.util.SecureRandomHashGenerators.generate;
import static org.youngmonkeys.vpn.constant.VpnConstants.ENROLLMENT_KEY_DISPLAY_LENGTH;
import static org.youngmonkeys.vpn.constant.VpnConstants.ENROLLMENT_KEY_PREFIX;

public class VpnEnrollmentKeyService {

    private final VpnEnrollmentKeyRepository enrollmentKeyRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;
    private final ClockProxy clock;

    public VpnEnrollmentKeyService(
        VpnEnrollmentKeyRepository enrollmentKeyRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter,
        ClockProxy clock
    ) {
        this.enrollmentKeyRepository = enrollmentKeyRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
        this.clock = clock;
    }

    public VpnCreatedEnrollmentKeyModel createEnrollmentKey(
        SaveVpnEnrollmentKeyModel model
    ) {
        String key = ENROLLMENT_KEY_PREFIX + generate(
            "vpnEnrollmentKey",
            model.getName()
        );
        VpnEnrollmentKey entity = modelToEntityConverter.toEntity(
            model,
            hashAccessToken(key),
            key.substring(0, ENROLLMENT_KEY_DISPLAY_LENGTH)
        );
        enrollmentKeyRepository.save(entity);
        return VpnCreatedEnrollmentKeyModel.builder()
            .enrollmentKeyId(entity.getId())
            .key(key)
            .build();
    }

    public VpnEnrollmentKeyModel getValidEnrollmentKey(String key) {
        if (isBlank(key) || !key.startsWith(ENROLLMENT_KEY_PREFIX)) {
            return null;
        }
        VpnEnrollmentKey entity = enrollmentKeyRepository.findByKeyHash(
            hashAccessToken(key)
        );
        if (entity == null
            || !VpnEnrollmentKeyStatus.ACTIVE.toString().equals(entity.getStatus())
            || (entity.getExpiredAt() != null
                && !entity.getExpiredAt().isAfter(clock.nowDateTime()))
            || (VpnEnrollmentKeyUsageType.ONE_TIME.toString().equals(entity.getUsageType())
                && entity.getUsedCount() > 0)
        ) {
            return null;
        }
        return entityToModelConverter.toModel(entity);
    }

    public boolean useEnrollmentKey(long enrollmentKeyId) {
        return enrollmentKeyRepository.updateUsedCountByIdAndUsable(
            enrollmentKeyId,
            VpnEnrollmentKeyUsageType.REUSABLE.toString()
        ) > 0;
    }

    public void updateEnrollmentKey(
        long enrollmentKeyId,
        SaveVpnEnrollmentKeyModel model
    ) {
        VpnEnrollmentKey entity = getEnrollmentKeyEntityByIdOrThrow(
            enrollmentKeyId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        enrollmentKeyRepository.save(entity);
    }

    public void deleteEnrollmentKey(long enrollmentKeyId) {
        enrollmentKeyRepository.delete(enrollmentKeyId);
    }

    public VpnEnrollmentKeyModel getEnrollmentKeyById(
        long enrollmentKeyId
    ) {
        return entityToModelConverter.toModel(
            enrollmentKeyRepository.findById(enrollmentKeyId)
        );
    }

    public VpnEnrollmentKeyModel getEnrollmentKeyByIdOrThrow(
        long enrollmentKeyId
    ) {
        return entityToModelConverter.toModel(
            getEnrollmentKeyEntityByIdOrThrow(enrollmentKeyId)
        );
    }

    public Map<Long, VpnEnrollmentKeyModel> getEnrollmentKeyMapByIds(
        Collection<Long> enrollmentKeyIds
    ) {
        if (enrollmentKeyIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return enrollmentKeyRepository
            .findListByIds(enrollmentKeyIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnEnrollmentKeyModel::getId, Function.identity())
            );
    }

    private VpnEnrollmentKey getEnrollmentKeyEntityByIdOrThrow(
        long enrollmentKeyId
    ) {
        VpnEnrollmentKey entity = enrollmentKeyRepository.findById(
            enrollmentKeyId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("enrollmentKey");
        }
        return entity;
    }
}
