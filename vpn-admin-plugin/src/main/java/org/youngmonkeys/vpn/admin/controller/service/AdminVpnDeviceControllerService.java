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

package org.youngmonkeys.vpn.admin.controller.service;

import com.tvd12.ezyhttp.core.exception.HttpBadRequestException;
import com.tvd12.ezyhttp.server.core.annotation.Service;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.vpn.admin.controller.decorator.AdminVpnDeviceModelDecorator;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnDevicePaginationParameterConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceResponse;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnDeviceService;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceService;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceTokenService;
import org.youngmonkeys.vpn.admin.service.AdminVpnNetworkService;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.model.SaveVpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnDeviceFilter;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static java.util.Collections.singletonMap;
import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModelBySortOrder;

@Service
@AllArgsConstructor
public class AdminVpnDeviceControllerService {

    private final AdminVpnNetworkService networkService;
    private final AdminVpnDeviceService deviceService;
    private final AdminVpnDeviceTokenService deviceTokenService;
    private final AdminPaginationVpnDeviceService paginationService;
    private final AdminVpnDevicePaginationParameterConverter paginationParameterConverter;
    private final AdminVpnDeviceModelDecorator deviceModelDecorator;

    public PaginationModel<AdminVpnDeviceResponse> getDevicePagination(
        DefaultVpnDeviceFilter filter,
        String sortOrder,
        String nextPageToken,
        String prevPageToken,
        boolean lastPage,
        int limit
    ) {
        PaginationModel<VpnDeviceModel> pagination = getPaginationModelBySortOrder(
            paginationService,
            paginationParameterConverter,
            filter,
            sortOrder,
            nextPageToken,
            prevPageToken,
            lastPage,
            limit
        );
        return deviceModelDecorator.decorateDevicePagination(pagination);
    }

    public AdminVpnDeviceResponse getDeviceById(long deviceId) {
        return deviceModelDecorator.decorateDevice(
            deviceService.getDeviceByIdOrThrow(deviceId)
        );
    }

    public List<AdminVpnDeviceResponse> getDevicesByKeywordPrefix(
        String keyword,
        int limit
    ) {
        return deviceModelDecorator.decorateDevices(
            deviceService.getDevicesByKeywordPrefix(keyword, limit)
        );
    }

    public void updateDevice(long deviceId, SaveVpnDeviceModel model) {
        VpnDeviceModel device = deviceService.getDeviceByIdOrThrow(deviceId);
        deviceService.updateDevice(
            deviceId,
            model.toBuilder()
                .status(device.getStatus())
                .build()
        );
        networkService.increasePeerVersion(device.getNetworkId());
    }

    public void approveDevice(long deviceId) {
        changeDeviceStatus(
            deviceId,
            Arrays.asList(
                VpnDeviceStatus.PENDING.toString(),
                VpnDeviceStatus.DISABLED.toString()
            ),
            VpnDeviceStatus.ACTIVE
        );
    }

    public void disableDevice(long deviceId) {
        changeDeviceStatus(
            deviceId,
            Arrays.asList(
                VpnDeviceStatus.PENDING.toString(),
                VpnDeviceStatus.ACTIVE.toString()
            ),
            VpnDeviceStatus.DISABLED
        );
    }

    public void revokeDevice(long deviceId) {
        changeDeviceStatus(
            deviceId,
            Arrays.asList(
                VpnDeviceStatus.PENDING.toString(),
                VpnDeviceStatus.ACTIVE.toString(),
                VpnDeviceStatus.DISABLED.toString()
            ),
            VpnDeviceStatus.REVOKED
        );
        deviceTokenService.deactivateDeviceTokensByDeviceId(deviceId);
    }

    private void changeDeviceStatus(
        long deviceId,
        Collection<String> fromStatuses,
        VpnDeviceStatus toStatus
    ) {
        VpnDeviceModel device = deviceService.getDeviceByIdOrThrow(deviceId);
        boolean changed = deviceService.updateDeviceStatus(
            deviceId,
            fromStatuses,
            toStatus.toString()
        );
        if (!changed) {
            throw new HttpBadRequestException(
                singletonMap("status", "invalid")
            );
        }
        networkService.increasePeerVersion(device.getNetworkId());
    }
}
