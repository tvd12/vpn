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
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnAccessRuleControllerService;
import org.youngmonkeys.vpn.entity.VpnAccessRuleStatus;
import org.youngmonkeys.vpn.entity.VpnAccessRuleTargetType;

import java.util.ArrayList;
import java.util.List;

import static org.youngmonkeys.ezyplatform.constant.CommonConstants.VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS;

@Authenticated
@Controller
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminVpnAccessRulesController {

    private final AdminVpnAccessRuleControllerService accessRuleControllerService;

    @DoGet("/access-rules")
    public View accessRulesGet() {
        return View.builder()
            .template("vpn/network/access-rules/list")
            .addVariable("accessRuleStatuses", VpnAccessRuleStatus.values())
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                messageKeys("", VpnAccessRuleTargetType.values())
            )
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                messageKeys("", VpnAccessRuleStatus.values())
            )
            .build();
    }

    @DoGet("/access-rules/add")
    public View accessRulesAddGet() {
        return newViewBuilder()
            .template("vpn/network/access-rules/add")
            .addVariable("sourceTypeValues", VpnAccessRuleTargetType.values())
            .addVariable("destinationTypeValues", VpnAccessRuleTargetType.values())
            .addVariable("accessRuleStatuses", VpnAccessRuleStatus.values())
            .build();
    }

    @DoGet("/access-rules/{id}/edit")
    public View accessRulesIdEditGet(
        @PathVariable long id
    ) {
        return newViewBuilder()
            .template("vpn/network/access-rules/edit")
            .addVariable(
                "accessRule",
                accessRuleControllerService.getAccessRuleById(id)
            )
            .addVariable("sourceTypeValues", VpnAccessRuleTargetType.values())
            .addVariable("destinationTypeValues", VpnAccessRuleTargetType.values())
            .addVariable("accessRuleStatuses", VpnAccessRuleStatus.values())
            .build();
    }

    @DoGet("/access-rules/{id}")
    public View accessRulesIdGet(
        @PathVariable long id
    ) {
        return newViewBuilder()
            .template("vpn/network/access-rules/details")
            .addVariable("enableEditButton", Boolean.TRUE)
            .addVariable(
                "accessRule",
                accessRuleControllerService.getAccessRuleById(id)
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
            .addVariable("currentParentTitle", "access_rules")
            .addVariable("currentParentURL", "/vpn/access-rules");
    }
}
