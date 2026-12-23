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

package org.youngmonkeys.vpn.admin.controller.view;

import com.tvd12.ezyfox.annotation.EzyFeature;
import com.tvd12.ezyhttp.server.core.annotation.Authenticated;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoGet;
import com.tvd12.ezyhttp.server.core.view.View;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.admin.manager.AdminDataAppenderManager;
import org.youngmonkeys.ezyplatform.rx.Reactive;
import org.youngmonkeys.vpn.admin.service.AdminVpnSettingService;

@Authenticated
@Controller
@EzyFeature("settings_management")
@AllArgsConstructor
public class AdminVpnSettingController {

    private final AdminVpnSettingService vpnSettingService;
    private final AdminDataAppenderManager dataAppenderManager;

    @SuppressWarnings("MethodLength")
    @DoGet("/settings")
    public View settingsGet() {
        return Reactive.multiple()
            .register(
                "requireDeviceApproval",
                vpnSettingService::isRequireDeviceApproval
            )
            .register(
                "deviceOfflineAfterSeconds",
                vpnSettingService::getDeviceOfflineAfterSeconds
            )
            .register(
                "deviceTokenExpirationDays",
                vpnSettingService::getDeviceTokenExpirationDays
            )
            .register(
                "pollIntervalSeconds",
                vpnSettingService::getPollIntervalSeconds
            )
            .register(
                "stunServers",
                vpnSettingService::getStunServers
            )
            .register(
                "tunMtu",
                vpnSettingService::getTunMtu
            )
            .blockingGet(it ->
                View.builder()
                    .template("vpn/setting/index")
                    .addVariables(it.valueMap())
                    .addVariable("dataAppenderManager", dataAppenderManager)
                    .build()
            );
    }
}
