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

package org.youngmonkeys.vpn.admin.service;

import com.tvd12.ezyhttp.server.core.annotation.Service;
import org.youngmonkeys.ezyplatform.admin.service.AdminSettingService;
import org.youngmonkeys.vpn.service.VpnSettingService;

import java.util.Collection;

import static org.youngmonkeys.vpn.constant.VpnConstants.*;

@Service
@SuppressWarnings("MethodCount")
public class AdminVpnSettingService extends VpnSettingService {

    private final AdminSettingService settingService;

    public AdminVpnSettingService(
        AdminSettingService settingService
    ) {
        super(settingService);
        this.settingService = settingService;
    }

    public void setRequireDeviceApproval(boolean value) {
        settingService.setBooleanValue(
            SETTING_KEY_REQUIRE_DEVICE_APPROVAL,
            value
        );
    }

    public void setDeviceOfflineAfterSeconds(int value) {
        settingService.setIntValue(
            SETTING_KEY_DEVICE_OFFLINE_AFTER_SECONDS,
            value
        );
    }

    public void setDeviceTokenExpirationDays(int value) {
        settingService.setIntValue(
            SETTING_KEY_DEVICE_TOKEN_EXPIRATION_DAYS,
            value
        );
    }

    public void setPollIntervalSeconds(int value) {
        settingService.setIntValue(
            SETTING_KEY_POLL_INTERVAL_SECONDS,
            value
        );
    }

    public void setStunServers(Collection<String> value) {
        settingService.setArrayValue(
            SETTING_KEY_STUN_SERVERS,
            value
        );
    }

    public void setTunMtu(int value) {
        settingService.setIntValue(
            SETTING_KEY_TUN_MTU,
            value
        );
    }
}
