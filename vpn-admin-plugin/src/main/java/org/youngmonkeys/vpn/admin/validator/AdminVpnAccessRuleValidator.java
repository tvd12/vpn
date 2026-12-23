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
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnAccessRuleRequest;
import org.youngmonkeys.vpn.entity.VpnAccessRuleStatus;
import org.youngmonkeys.vpn.entity.VpnAccessRuleTargetType;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isEnumValue;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isOverLength;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.throwIfHasErrors;
import static org.youngmonkeys.vpn.constant.VpnConstants.ALL_PORTS;

@EzySingleton
public class AdminVpnAccessRuleValidator {

    private static final int MAX_PORT = 65535;
    private static final Pattern DEVICE_ID_PATTERN = Pattern.compile("^[1-9]\\d{0,18}$");
    private static final Pattern PORT_RANGE_PATTERN = Pattern.compile("^\\d{1,5}(-\\d{1,5})?$");

    public void validate(AdminSaveVpnAccessRuleRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (isBlank(request.getName())) {
            errors.put("name", "required");
        } else if (isOverLength(request.getName(), 120)) {
            errors.put("name", "tooLong");
        }
        if (isBlank(request.getSourceType())) {
            errors.put("sourceType", "required");
        } else if (!isEnumValue(VpnAccessRuleTargetType.class, request.getSourceType().trim())) {
            errors.put("sourceType", "invalid");
        }
        if (isOverLength(request.getSourceValue(), 255)) {
            errors.put("sourceValue", "tooLong");
        } else if (isInvalidTargetValue(request.getSourceType(), request.getSourceValue())) {
            errors.put("sourceValue", isBlank(request.getSourceValue()) ? "required" : "invalid");
        }
        if (isBlank(request.getDestinationType())) {
            errors.put("destinationType", "required");
        } else if (!isEnumValue(
            VpnAccessRuleTargetType.class,
            request.getDestinationType().trim()
        )) {
            errors.put("destinationType", "invalid");
        }
        if (isOverLength(request.getDestinationValue(), 255)) {
            errors.put("destinationValue", "tooLong");
        } else if (isInvalidTargetValue(
            request.getDestinationType(),
            request.getDestinationValue()
        )) {
            errors.put(
                "destinationValue",
                isBlank(request.getDestinationValue()) ? "required" : "invalid"
            );
        }
        if (isOverLength(request.getPorts(), 255)) {
            errors.put("ports", "tooLong");
        } else if (!isValidPorts(request.getPorts())) {
            errors.put("ports", "invalid");
        }
        if (request.getPriority() < 0) {
            errors.put("priority", "invalid");
        }
        if (!isBlank(request.getStatus())
            && !isEnumValue(VpnAccessRuleStatus.class, request.getStatus().trim())
        ) {
            errors.put("status", "invalid");
        }
        throwIfHasErrors(errors);
    }

    private static boolean isInvalidTargetValue(String type, String value) {
        if (isBlank(type)) {
            return false;
        }
        String targetType = type.trim();
        if (VpnAccessRuleTargetType.TAG.toString().equals(targetType)) {
            return isBlank(value);
        }
        if (VpnAccessRuleTargetType.DEVICE.toString().equals(targetType)) {
            return isBlank(value) || !DEVICE_ID_PATTERN.matcher(value.trim()).matches();
        }
        return false;
    }

    private static boolean isValidPorts(String ports) {
        if (isBlank(ports) || ALL_PORTS.equals(ports.trim())) {
            return true;
        }
        for (String item : ports.split(",")) {
            String value = item.trim();
            if (!PORT_RANGE_PATTERN.matcher(value).matches()) {
                return false;
            }
            String[] bounds = value.split("-");
            int from = Integer.parseInt(bounds[0]);
            int to = bounds.length > 1 ? Integer.parseInt(bounds[1]) : from;
            if (from < 1 || to > MAX_PORT || from > to) {
                return false;
            }
        }
        return true;
    }
}
