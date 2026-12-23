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
import com.tvd12.ezyfox.util.EzyLoggable;
import com.tvd12.ezyhttp.core.exception.HttpBadRequestException;
import org.youngmonkeys.vpn.admin.request.AdminSaveSettingsRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@EzySingleton
public class AdminSettingsValidator extends EzyLoggable {

    private static final int MAX_PORT = 65535;
    private static final Pattern HOST_AND_PORT_PATTERN =
        Pattern.compile("^([A-Za-z0-9.-]+):(\\d{1,5})$");

    @SuppressWarnings("MethodLength")
    public void validate(AdminSaveSettingsRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (request.getDeviceOfflineAfterSeconds() < 30) {
            errors.put("deviceOfflineAfterSeconds", "invalid");
        }
        if (request.getDeviceTokenExpirationDays() < 1) {
            errors.put("deviceTokenExpirationDays", "invalid");
        }
        if (request.getPollIntervalSeconds() < 5
            || request.getPollIntervalSeconds() > 3600
        ) {
            errors.put("pollIntervalSeconds", "invalid");
        }
        if (request.getTunMtu() < 1280 || request.getTunMtu() > 1500) {
            errors.put("tunMtu", "invalid");
        }
        for (String stunServer : request.getStunServers()) {
            if (!isValidHostAndPort(stunServer)) {
                errors.put("stunServers", "invalid");
                break;
            }
        }
        if (!errors.isEmpty()) {
            throw new HttpBadRequestException(errors);
        }
    }

    private static boolean isValidHostAndPort(String value) {
        Matcher matcher = HOST_AND_PORT_PATTERN.matcher(value);
        if (!matcher.matches()) {
            return false;
        }
        int port = Integer.parseInt(matcher.group(2));
        return port > 0 && port <= MAX_PORT;
    }
}
