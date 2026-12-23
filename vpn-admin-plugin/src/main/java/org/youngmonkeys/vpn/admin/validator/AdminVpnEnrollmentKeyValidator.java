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
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnEnrollmentKeyRequest;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyStatus;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyUsageType;

import java.util.HashMap;
import java.util.Map;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isEnumValue;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isInvalidDate;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isOverLength;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.throwIfHasErrors;

@EzySingleton
public class AdminVpnEnrollmentKeyValidator {

    public void validate(AdminSaveVpnEnrollmentKeyRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (isBlank(request.getName())) {
            errors.put("name", "required");
        } else if (isOverLength(request.getName(), 120)) {
            errors.put("name", "tooLong");
        }
        if (isBlank(request.getUsageType())) {
            errors.put("usageType", "required");
        } else if (!isEnumValue(VpnEnrollmentKeyUsageType.class, request.getUsageType().trim())) {
            errors.put("usageType", "invalid");
        }
        if (isOverLength(request.getTags(), 500)) {
            errors.put("tags", "tooLong");
        }
        if (isInvalidDate(request.getExpiredAt())) {
            errors.put("expiredAt", "invalid");
        }
        if (!isBlank(request.getStatus())
            && !isEnumValue(VpnEnrollmentKeyStatus.class, request.getStatus().trim())
        ) {
            errors.put("status", "invalid");
        }
        throwIfHasErrors(errors);
    }
}
