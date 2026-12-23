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

import org.youngmonkeys.ezyplatform.service.MutableSettingService;
import org.youngmonkeys.ezyplatform.service.SettingService;

import java.util.List;

import static org.youngmonkeys.vpn.constant.VpnConstants.*;

@SuppressWarnings("MethodCount")
public class VpnSettingService {

    private final SettingService settingService;

    public VpnSettingService(
        MutableSettingService settingService
    ) {
        this.settingService = settingService;
    }

    public boolean isRequireDeviceApproval() {
        return settingService.getBooleanValue(
            SETTING_KEY_REQUIRE_DEVICE_APPROVAL,
            Boolean.TRUE
        );
    }

    public int getDeviceOfflineAfterSeconds() {
        return settingService.getIntValue(
            SETTING_KEY_DEVICE_OFFLINE_AFTER_SECONDS,
            DEFAULT_DEVICE_OFFLINE_AFTER_SECONDS
        );
    }

    public int getDeviceTokenExpirationDays() {
        return settingService.getIntValue(
            SETTING_KEY_DEVICE_TOKEN_EXPIRATION_DAYS,
            DEFAULT_DEVICE_TOKEN_EXPIRATION_DAYS
        );
    }

    public int getPollIntervalSeconds() {
        return settingService.getIntValue(
            SETTING_KEY_POLL_INTERVAL_SECONDS,
            DEFAULT_POLL_INTERVAL_SECONDS
        );
    }

    public List<String> getStunServers() {
        List<String> answer = settingService.getListStringValue(
            SETTING_KEY_STUN_SERVERS
        );
        return answer == null || answer.isEmpty()
            ? DEFAULT_STUN_SERVERS
            : answer;
    }

    public int getTunMtu() {
        return settingService.getIntValue(
            SETTING_KEY_TUN_MTU,
            DEFAULT_TUN_MTU
        );
    }
}
