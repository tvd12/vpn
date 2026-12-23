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

import com.tvd12.ezyfox.util.Next;
import org.youngmonkeys.ezyplatform.exception.BadRequestException;
import org.youngmonkeys.ezyplatform.exception.ResourceNotFoundException;
import org.youngmonkeys.ezyplatform.time.ClockProxy;
import org.youngmonkeys.vpn.converter.VpnEntityToModelConverter;
import org.youngmonkeys.vpn.converter.VpnModelToEntityConverter;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.vpn.model.SaveVpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.repo.VpnDeviceRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyLists.newArrayList;
import static org.youngmonkeys.vpn.constant.VpnConstants.DEVICE_LAST_SEEN_TOUCH_INTERVAL_MILLIS;
import static org.youngmonkeys.vpn.util.VpnKeywords.toKeywordPrefix;

public class VpnDeviceService {

    private final VpnDeviceRepository deviceRepository;
    private final VpnEntityToModelConverter entityToModelConverter;
    private final VpnModelToEntityConverter modelToEntityConverter;
    private final ClockProxy clock;

    public VpnDeviceService(
        VpnDeviceRepository deviceRepository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnModelToEntityConverter modelToEntityConverter,
        ClockProxy clock
    ) {
        this.deviceRepository = deviceRepository;
        this.entityToModelConverter = entityToModelConverter;
        this.modelToEntityConverter = modelToEntityConverter;
        this.clock = clock;
    }

    public long addDevice(
        SaveVpnDeviceModel model
    ) {
        VpnDevice entity = modelToEntityConverter.toEntity(model);
        deviceRepository.save(entity);
        return entity.getId();
    }

    public void updateDevice(
        long deviceId,
        SaveVpnDeviceModel model
    ) {
        VpnDevice entity = getDeviceEntityByIdOrThrow(
            deviceId
        );
        modelToEntityConverter.mergeToEntity(model, entity);
        deviceRepository.save(entity);
    }

    public void deleteDevice(long deviceId) {
        deviceRepository.delete(deviceId);
    }

    public VpnDeviceModel getDeviceById(
        long deviceId
    ) {
        return entityToModelConverter.toModel(
            deviceRepository.findById(deviceId)
        );
    }

    public VpnDeviceModel getDeviceByIdOrThrow(
        long deviceId
    ) {
        return entityToModelConverter.toModel(
            getDeviceEntityByIdOrThrow(deviceId)
        );
    }

    public Map<Long, VpnDeviceModel> getDeviceMapByIds(
        Collection<Long> deviceIds
    ) {
        if (deviceIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return deviceRepository
            .findListByIds(deviceIds)
            .stream()
            .map(entityToModelConverter::toModel)
            .collect(
                Collectors.toMap(VpnDeviceModel::getId, Function.identity())
            );
    }

    private VpnDevice getDeviceEntityByIdOrThrow(
        long deviceId
    ) {
        VpnDevice entity = deviceRepository.findById(
            deviceId
        );
        if (entity == null) {
            throw new ResourceNotFoundException("device");
        }
        return entity;
    }

    public List<VpnDeviceModel> getDevicesByKeywordPrefix(
        String keywordPrefix,
        int limit
    ) {
        String keyword = toKeywordPrefix(keywordPrefix);
        if (keyword == null) {
            return Collections.emptyList();
        }
        return newArrayList(
            deviceRepository.findByKeywordPrefix(
                keyword,
                Next.limit(limit)
            ),
            entityToModelConverter::toModel
        );
    }

    public VpnDeviceModel getDeviceByPublicKey(String publicKey) {
        return entityToModelConverter.toModel(
            deviceRepository.findByPublicKey(publicKey)
        );
    }

    public Set<String> getIpv4AddressesByNetworkId(long networkId) {
        Set<String> answer = new HashSet<>();
        deviceRepository
            .findIpv4AddressesByNetworkId(networkId)
            .forEach(it -> answer.add(it.getIpv4Address()));
        return answer;
    }

    public boolean updateDeviceStatus(
        long deviceId,
        Collection<String> fromStatuses,
        String toStatus
    ) {
        LocalDateTime now = clock.nowDateTime();
        return deviceRepository.updateStatusByIdAndStatusIn(
            deviceId,
            fromStatuses,
            toStatus,
            now
        ) > 0;
    }

    public List<VpnDeviceModel> getDevicesByNetworkIdAndStatus(
        long networkId,
        String status
    ) {
        return newArrayList(
            deviceRepository.findByNetworkIdAndStatus(networkId, status),
            entityToModelConverter::toModel
        );
    }

    public boolean isDeviceOnline(
        VpnDeviceModel device,
        int offlineAfterSeconds
    ) {
        long now = clock.toTimestamp(clock.nowDateTime());
        return device.getLastSeenAt() > 0
            && now - device.getLastSeenAt() <= offlineAfterSeconds * 1000L;
    }

    public void touchDevice(VpnDeviceModel device) {
        LocalDateTime now = clock.nowDateTime();
        long nowMillis = clock.toTimestamp(now);
        if (nowMillis - device.getLastSeenAt() >= DEVICE_LAST_SEEN_TOUCH_INTERVAL_MILLIS) {
            deviceRepository.updateLastSeenAtById(device.getId(), now);
        }
    }

    public void updateDevicePublicKey(long deviceId, String publicKey) {
        try {
            deviceRepository.updatePublicKeyById(
                deviceId,
                publicKey,
                clock.nowDateTime()
            );
        } catch (Exception e) {
            VpnDevice existed = deviceRepository.findByPublicKey(publicKey);
            if (existed != null && existed.getId() != deviceId) {
                throw new BadRequestException(
                    Collections.singletonMap("publicKey", "duplicated")
                );
            }
            throw e;
        }
    }
}
