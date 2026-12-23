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

package org.youngmonkeys.vpn.admin.controller.decorator;

import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.converter.AdminVpnModelToResponseConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentDeviceResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentHeartbeatResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentPeersResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentRegisterResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentTokenResponse;
import org.youngmonkeys.vpn.admin.service.AdminVpnPeerService;
import org.youngmonkeys.vpn.admin.service.AdminVpnSettingService;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnIssuedDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnNetworkModel;
import org.youngmonkeys.vpn.model.VpnRegisteredDeviceModel;

import java.util.Collections;

@EzySingleton
@AllArgsConstructor
public class AdminVpnAgentModelDecorator {

    private final AdminVpnPeerService peerService;
    private final AdminVpnSettingService settingService;
    private final AdminVpnModelToResponseConverter modelToResponseConverter;

    public AdminVpnAgentDeviceResponse decorateAgentDevice(
        VpnDeviceModel device
    ) {
        return modelToResponseConverter.toAgentDeviceResponse(device);
    }

    public AdminVpnAgentRegisterResponse decorateAgentRegistration(
        VpnRegisteredDeviceModel registeredDevice,
        VpnNetworkModel network
    ) {
        return modelToResponseConverter.toAgentRegisterResponse(
            registeredDevice,
            network,
            settingService.getTunMtu(),
            settingService.getStunServers(),
            settingService.getPollIntervalSeconds()
        );
    }

    public AdminVpnAgentHeartbeatResponse decorateAgentHeartbeat(
        VpnDeviceModel device,
        VpnDeviceTokenModel deviceToken,
        long version
    ) {
        return modelToResponseConverter.toAgentHeartbeatResponse(
            device,
            deviceToken,
            version,
            settingService.getTunMtu(),
            settingService.getStunServers(),
            settingService.getPollIntervalSeconds()
        );
    }

    public AdminVpnAgentTokenResponse decorateAgentToken(
        VpnIssuedDeviceTokenModel issuedToken
    ) {
        return modelToResponseConverter.toAgentTokenResponse(issuedToken);
    }

    public AdminVpnAgentPeersResponse decorateAgentPeers(
        VpnDeviceModel device,
        long version
    ) {
        return modelToResponseConverter.toAgentPeersResponse(
            version,
            true,
            peerService.getPeers(
                device,
                settingService.getDeviceOfflineAfterSeconds()
            )
        );
    }

    public AdminVpnAgentPeersResponse decorateAgentUnchangedPeers(long version) {
        return modelToResponseConverter.toAgentPeersResponse(
            version,
            false,
            Collections.emptyList()
        );
    }
}
