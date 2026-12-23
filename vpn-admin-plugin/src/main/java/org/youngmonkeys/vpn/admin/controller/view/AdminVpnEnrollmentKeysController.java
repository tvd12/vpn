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
import com.tvd12.ezyhttp.server.core.annotation.PathVariable;
import com.tvd12.ezyhttp.server.core.view.View;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnEnrollmentKeyControllerService;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyStatus;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKeyUsageType;

import java.util.ArrayList;
import java.util.List;

import static org.youngmonkeys.ezyplatform.constant.CommonConstants.VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS;

@Authenticated
@Controller
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminVpnEnrollmentKeysController {

    private final AdminVpnEnrollmentKeyControllerService enrollmentKeyControllerService;

    @DoGet("/enrollment-keys")
    public View enrollmentKeysGet() {
        return View.builder()
            .template("vpn/network/enrollment-keys/list")
            .addVariable("enrollmentKeyStatuses", VpnEnrollmentKeyStatus.values())
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                messageKeys("", VpnEnrollmentKeyUsageType.values())
            )
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                messageKeys("", VpnEnrollmentKeyStatus.values())
            )
            .build();
    }

    @DoGet("/enrollment-keys/add")
    public View enrollmentKeysAddGet() {
        return newViewBuilder()
            .template("vpn/network/enrollment-keys/add")
            .addVariable("usageTypeValues", VpnEnrollmentKeyUsageType.values())
            .addVariable("enrollmentKeyStatuses", VpnEnrollmentKeyStatus.values())
            .build();
    }

    @DoGet("/enrollment-keys/{id}/edit")
    public View enrollmentKeysIdEditGet(
        @PathVariable long id
    ) {
        return newViewBuilder()
            .template("vpn/network/enrollment-keys/edit")
            .addVariable(
                "enrollmentKey",
                enrollmentKeyControllerService.getEnrollmentKeyById(id)
            )
            .addVariable("usageTypeValues", VpnEnrollmentKeyUsageType.values())
            .addVariable("enrollmentKeyStatuses", VpnEnrollmentKeyStatus.values())
            .build();
    }

    @DoGet("/enrollment-keys/{id}")
    public View enrollmentKeysIdGet(
        @PathVariable long id
    ) {
        return newViewBuilder()
            .template("vpn/network/enrollment-keys/details")
            .addVariable("enableEditButton", Boolean.TRUE)
            .addVariable(
                "enrollmentKey",
                enrollmentKeyControllerService.getEnrollmentKeyById(id)
            )
            .build();
    }

    private static List<String> messageKeys(String prefix, Enum<?>[] values) {
        List<String> answer = new ArrayList<>();
        for (Enum<?> value : values) {
            answer.add(prefix + value.toString().toLowerCase());
        }
        return answer;
    }

    private View.Builder newViewBuilder() {
        return View.builder()
            .addVariable("currentParentTitle", "enrollment_keys")
            .addVariable("currentParentURL", "/vpn/enrollment-keys");
    }
}
