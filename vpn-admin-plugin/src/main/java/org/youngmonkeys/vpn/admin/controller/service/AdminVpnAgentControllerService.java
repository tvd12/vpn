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

import com.tvd12.ezyhttp.server.core.annotation.Service;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.controller.decorator.AdminVpnAgentModelDecorator;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentDeviceResponse;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceTokenService;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;

@Service
@AllArgsConstructor
public class AdminVpnAgentControllerService {

    private final AdminVpnDeviceTokenService deviceTokenService;
    private final AdminVpnAgentModelDecorator agentModelDecorator;

    public AdminVpnAgentDeviceResponse getAgentDevice(
        VpnDeviceTokenModel deviceToken,
        VpnDeviceModel device
    ) {
        deviceTokenService.touchDeviceToken(deviceToken);
        return agentModelDecorator.decorateAgentDevice(device);
    }
}
