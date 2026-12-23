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
import com.tvd12.ezyhttp.server.core.annotation.Api;
import com.tvd12.ezyhttp.server.core.annotation.Authenticated;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoPost;
import com.tvd12.ezyhttp.server.core.annotation.RequestBody;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.annotation.AdminId;
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnAgentControllerService;
import org.youngmonkeys.vpn.admin.converter.AdminVpnRequestToModelConverter;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentRegisterRequest;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentRegisterResponse;
import org.youngmonkeys.vpn.admin.validator.AdminVpnAgentValidator;

import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_REGISTER;

@Api
@Authenticated
@Controller("/api/v1")
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminApiVpnAgentRegisterController {

    private final AdminVpnAgentValidator agentValidator;
    private final AdminVpnAgentControllerService agentControllerService;
    private final AdminVpnRequestToModelConverter requestToModelConverter;

    @Description("Register a device for the current admin")
    @DoPost(URI_AGENT_REGISTER)
    public AdminVpnAgentRegisterResponse agentRegisterPost(
        @AdminId long adminId,
        @RequestBody AdminVpnAgentRegisterRequest request
    ) {
        agentValidator.validateRegisterRequest(request);
        return agentControllerService.registerDeviceByAdmin(
            requestToModelConverter.toRegisterDeviceModel(request),
            adminId
        );
    }
}
