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

package org.youngmonkeys.vpn.admin.validator;

import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import com.tvd12.ezyhttp.core.exception.HttpForbiddenException;
import com.tvd12.ezyhttp.core.exception.HttpUnauthorizedException;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceService;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceTokenService;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;

import static java.util.Collections.singletonMap;

@EzySingleton
@AllArgsConstructor
public class AdminVpnAgentValidator {

    private final AdminVpnDeviceService deviceService;
    private final AdminVpnDeviceTokenService deviceTokenService;

    public VpnDeviceTokenModel validateDeviceToken(String token) {
        VpnDeviceTokenModel deviceToken = deviceTokenService
            .getValidDeviceToken(token);
        if (deviceToken == null) {
            throw new HttpUnauthorizedException(
                singletonMap("deviceToken", "invalid")
            );
        }
        return deviceToken;
    }

    public VpnDeviceModel validateAgentDevice(long deviceId) {
        VpnDeviceModel device = deviceService.getDeviceById(deviceId);
        if (device == null
            || VpnDeviceStatus.REVOKED.toString().equals(device.getStatus())
        ) {
            throw new HttpUnauthorizedException(
                singletonMap("device", "revoked")
            );
        }
        if (VpnDeviceStatus.DISABLED.toString().equals(device.getStatus())) {
            throw new HttpForbiddenException(
                singletonMap("device", "disabled")
            );
        }
        return device;
    }
}
