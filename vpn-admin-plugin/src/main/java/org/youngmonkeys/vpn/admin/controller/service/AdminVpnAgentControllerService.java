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

import com.tvd12.ezyhttp.core.exception.HttpUnauthorizedException;
import com.tvd12.ezyhttp.server.core.annotation.Service;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.controller.decorator.AdminVpnAgentModelDecorator;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentDeviceResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentRegisterResponse;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceRegistrationService;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceTokenService;
import org.youngmonkeys.vpn.admin.service.AdminVpnEnrollmentKeyService;
import org.youngmonkeys.vpn.admin.service.AdminVpnNetworkService;
import org.youngmonkeys.vpn.admin.service.AdminVpnSettingService;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnRegisterDeviceModel;
import org.youngmonkeys.vpn.model.VpnRegisteredDeviceModel;

import static java.util.Collections.singletonMap;
import static org.youngmonkeys.ezyplatform.constant.CommonTableNames.TABLE_NAME_ADMIN;
import static org.youngmonkeys.vpn.constant.VpnTableNames.TABLE_NAME_ENROLLMENT_KEY;

@Service
@AllArgsConstructor
public class AdminVpnAgentControllerService {

    private final AdminVpnNetworkService networkService;
    private final AdminVpnSettingService settingService;
    private final AdminVpnDeviceTokenService deviceTokenService;
    private final AdminVpnEnrollmentKeyService enrollmentKeyService;
    private final AdminVpnDeviceRegistrationService deviceRegistrationService;
    private final AdminVpnAgentModelDecorator agentModelDecorator;

    public AdminVpnAgentDeviceResponse getAgentDevice(
        VpnDeviceTokenModel deviceToken,
        VpnDeviceModel device
    ) {
        deviceTokenService.touchDeviceToken(deviceToken);
        return agentModelDecorator.decorateAgentDevice(device);
    }

    public AdminVpnAgentRegisterResponse registerDeviceByAdmin(
        VpnRegisterDeviceModel model,
        long adminId
    ) {
        VpnDeviceStatus status = settingService.isRequireDeviceApproval()
            ? VpnDeviceStatus.PENDING
            : VpnDeviceStatus.ACTIVE;
        return registerDevice(
            model.toBuilder()
                .ownerType(TABLE_NAME_ADMIN)
                .ownerId(adminId)
                .status(status.toString())
                .build(),
            networkService.getOrCreateDefaultNetwork()
        );
    }

    public AdminVpnAgentRegisterResponse enrollDevice(
        VpnRegisterDeviceModel model,
        VpnEnrollmentKeyModel enrollmentKey
    ) {
        if (!enrollmentKeyService.useEnrollmentKey(enrollmentKey.getId())) {
            throw new HttpUnauthorizedException(
                singletonMap("enrollmentKey", "invalid")
            );
        }
        VpnNetworkModel network = networkService.getNetworkById(
            enrollmentKey.getNetworkId()
        );
        return registerDevice(
            model.toBuilder()
                .ownerType(TABLE_NAME_ENROLLMENT_KEY)
                .ownerId(enrollmentKey.getId())
                .tags(enrollmentKey.getTags())
                .status(VpnDeviceStatus.ACTIVE.toString())
                .build(),
            network != null ? network : networkService.getOrCreateDefaultNetwork()
        );
    }

    private AdminVpnAgentRegisterResponse registerDevice(
        VpnRegisterDeviceModel model,
        VpnNetworkModel network
    ) {
        VpnRegisteredDeviceModel registeredDevice = deviceRegistrationService
            .registerDevice(
                model,
                network,
                settingService.getDeviceTokenExpirationDays()
            );
        return agentModelDecorator.decorateAgentRegistration(
            registeredDevice,
            network
        );
    }
}
