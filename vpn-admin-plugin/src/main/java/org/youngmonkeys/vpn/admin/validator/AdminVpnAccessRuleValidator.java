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

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isEnumValue;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isOverLength;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.throwIfHasErrors;

@EzySingleton
public class AdminVpnAccessRuleValidator {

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
        }
        if (isOverLength(request.getPorts(), 255)) {
            errors.put("ports", "tooLong");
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
}
