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
import org.youngmonkeys.vpn.entity.VpnDeviceToken;
import org.youngmonkeys.vpn.entity.VpnDeviceTokenStatus;
import org.youngmonkeys.vpn.model.SaveVpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnIssuedDeviceTokenModel;
import org.youngmonkeys.vpn.repo.VpnDeviceTokenRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.ezyplatform.util.AccessTokens.hashAccessToken;
import static org.youngmonkeys.ezyplatform.util.SecureRandomHashGenerators.generate;
import static org.youngmonkeys.vpn.constant.VpnConstants.DEVICE_TOKEN_PREFIX;
import static org.youngmonkeys.vpn.constant.VpnConstants.DEVICE_TOKEN_RENEW_GRACE_HOURS;
import static org.youngmonkeys.vpn.constant.VpnConstants.DEVICE_TOKEN_TOUCH_INTERVAL_MILLIS;

public class VpnDeviceTokenService {

    private final VpnDeviceTokenRepository deviceTokenRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;
    private final ClockProxy clock;

    public VpnDeviceTokenService(
        VpnDeviceTokenRepository deviceTokenRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter,
        ClockProxy clock
    ) {
        this.deviceTokenRepository = deviceTokenRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
        this.clock = clock;
    }

    public VpnIssuedDeviceTokenModel issueDeviceToken(
        long deviceId,
        int expirationDays
    ) {
        String token = DEVICE_TOKEN_PREFIX + generate(
            "vpnDeviceToken",
            String.valueOf(deviceId)
        );
        long expiredAt = clock.toTimestamp(
            clock.nowDateTime().plusDays(expirationDays)
        );
        long deviceTokenId = addDeviceToken(
            SaveVpnDeviceTokenModel.builder()
                .deviceId(deviceId)
                .tokenHash(hashAccessToken(token))
                .expiredAt(expiredAt)
                .status(VpnDeviceTokenStatus.ACTIVE.toString())
                .build()
        );
        return VpnIssuedDeviceTokenModel.builder()
            .deviceTokenId(deviceTokenId)
            .token(token)
            .expiredAt(expiredAt)
            .build();
    }

    public VpnIssuedDeviceTokenModel renewDeviceToken(
        VpnDeviceTokenModel deviceToken,
        int expirationDays
    ) {
        VpnIssuedDeviceTokenModel issuedToken = issueDeviceToken(
            deviceToken.getDeviceId(),
            expirationDays
        );
        LocalDateTime now = clock.nowDateTime();
        deviceTokenRepository.updateExpiredAtByIdAndExpiredAtGt(
            deviceToken.getId(),
            now.plusHours(DEVICE_TOKEN_RENEW_GRACE_HOURS),
            now
        );
        return issuedToken;
    }

    public VpnDeviceTokenModel getValidDeviceToken(String token) {
        if (isBlank(token) || !token.startsWith(DEVICE_TOKEN_PREFIX)) {
            return null;
        }
        VpnDeviceToken entity = deviceTokenRepository.findByTokenHash(
            hashAccessToken(token)
        );
        if (entity == null
            || !VpnDeviceTokenStatus.ACTIVE.toString().equals(entity.getStatus())
            || !entity.getExpiredAt().isAfter(clock.nowDateTime())
        ) {
            return null;
        }
        return entityToModelConverter.toModel(entity);
    }

    public void touchDeviceToken(VpnDeviceTokenModel model) {
        LocalDateTime now = clock.nowDateTime();
        long elapsed = clock.toTimestamp(now) - model.getLastUsedAt();
        if (elapsed >= DEVICE_TOKEN_TOUCH_INTERVAL_MILLIS) {
            deviceTokenRepository.updateLastUsedAtById(model.getId(), now);
        }
    }

    public void deactivateDeviceTokensByDeviceId(long deviceId) {
        LocalDateTime now = clock.nowDateTime();
        deviceTokenRepository.updateStatusByDeviceIdAndStatus(
            deviceId,
            VpnDeviceTokenStatus.ACTIVE.toString(),
            VpnDeviceTokenStatus.INACTIVE.toString(),
            now
        );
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
