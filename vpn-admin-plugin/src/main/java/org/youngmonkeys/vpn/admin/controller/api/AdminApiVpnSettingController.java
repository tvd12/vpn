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

package org.youngmonkeys.vpn.admin.controller.api;

import com.tvd12.ezyfox.annotation.EzyFeature;
import com.tvd12.ezyhttp.core.annotation.Description;
import com.tvd12.ezyhttp.core.response.ResponseEntity;
import com.tvd12.ezyhttp.server.core.annotation.Api;
import com.tvd12.ezyhttp.server.core.annotation.Authenticated;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoPut;
import com.tvd12.ezyhttp.server.core.annotation.RequestBody;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.rx.Reactive;
import org.youngmonkeys.vpn.admin.request.AdminSaveSettingsRequest;
import org.youngmonkeys.vpn.admin.service.AdminVpnSettingService;
import org.youngmonkeys.vpn.admin.validator.AdminSettingsValidator;

@Api
@Authenticated
@Controller("/api/v1")
@EzyFeature("settings_management")
@AllArgsConstructor
public class AdminApiVpnSettingController {

    private final AdminVpnSettingService vpnSettingService;
    private final AdminSettingsValidator settingsValidator;

    @SuppressWarnings("MethodLength")
    @Description("Update setting")
    @DoPut("/settings")
    public ResponseEntity settingsPut(
        @RequestBody AdminSaveSettingsRequest request
    ) {
        settingsValidator.validate(request);
        Reactive.multiple()
            .registerOperation(() ->
                vpnSettingService.setRequireDeviceApproval(
                    request.isRequireDeviceApproval()
                )
            )
            .registerOperation(() ->
                vpnSettingService.setDeviceOfflineAfterSeconds(
                    request.getDeviceOfflineAfterSeconds()
                )
            )
            .registerOperation(() ->
                vpnSettingService.setDeviceTokenExpirationDays(
                    request.getDeviceTokenExpirationDays()
                )
            )
            .registerOperation(() ->
                vpnSettingService.setPollIntervalSeconds(
                    request.getPollIntervalSeconds()
                )
            )
            .registerOperation(() ->
                vpnSettingService.setStunServers(
                    request.getStunServers()
                )
            )
            .registerOperation(() ->
                vpnSettingService.setTunMtu(
                    request.getTunMtu()
                )
            )
            .blockingExecute();
        return ResponseEntity.noContent();
    }
}
