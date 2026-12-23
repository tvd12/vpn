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

import com.tvd12.ezyhttp.core.response.ResponseEntity;
import com.tvd12.ezyhttp.server.core.annotation.Api;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoGet;
import com.tvd12.ezyhttp.server.core.annotation.DoPost;
import com.tvd12.ezyhttp.server.core.annotation.DoPut;
import com.tvd12.ezyhttp.server.core.annotation.RequestBody;
import com.tvd12.ezyhttp.server.core.annotation.RequestHeader;
import com.tvd12.ezyhttp.server.core.annotation.RequestParam;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnAgentControllerService;
import org.youngmonkeys.vpn.admin.converter.AdminVpnRequestToModelConverter;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentHeartbeatRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentKeyRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentRegisterRequest;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentDeviceResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentHeartbeatResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentPeersResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentRegisterResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnAgentTokenResponse;
import org.youngmonkeys.vpn.admin.validator.AdminVpnAgentValidator;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;

import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_ENROLL;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_HEARTBEAT;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_KEY;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_ME;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_PEERS;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.URI_AGENT_TOKEN_RENEW;
import static org.youngmonkeys.vpn.constant.VpnConstants.HEADER_NAME_DEVICE_TOKEN;
import static org.youngmonkeys.vpn.constant.VpnConstants.HEADER_NAME_ENROLLMENT_KEY;

@Api
@Controller("/api/v1")
@AllArgsConstructor
public class AdminApiVpnAgentController {

    private final AdminVpnAgentValidator agentValidator;
    private final AdminVpnAgentControllerService agentControllerService;
    private final AdminVpnRequestToModelConverter requestToModelConverter;

    @DoGet(URI_AGENT_ME)
    public AdminVpnAgentDeviceResponse agentMeGet(
        @RequestHeader(HEADER_NAME_DEVICE_TOKEN) String deviceToken
    ) {
        VpnDeviceTokenModel token = agentValidator.validateDeviceToken(deviceToken);
        VpnDeviceModel device = agentValidator.validateAgentDevice(
            token.getDeviceId()
        );
        return agentControllerService.getAgentDevice(token, device);
    }

    @DoPost(URI_AGENT_ENROLL)
    public AdminVpnAgentRegisterResponse agentEnrollPost(
        @RequestHeader(HEADER_NAME_ENROLLMENT_KEY) String enrollmentKey,
        @RequestBody AdminVpnAgentRegisterRequest request
    ) {
        VpnEnrollmentKeyModel key = agentValidator.validateEnrollmentKey(enrollmentKey);
        agentValidator.validateRegisterRequest(request);
        return agentControllerService.enrollDevice(
            requestToModelConverter.toRegisterDeviceModel(request),
            key
        );
    }

    @DoPut(URI_AGENT_HEARTBEAT)
    public AdminVpnAgentHeartbeatResponse agentHeartbeatPut(
        @RequestHeader(HEADER_NAME_DEVICE_TOKEN) String deviceToken,
        @RequestBody AdminVpnAgentHeartbeatRequest request
    ) {
        VpnDeviceTokenModel token = agentValidator.validateDeviceToken(deviceToken);
        VpnDeviceModel device = agentValidator.validateAgentDevice(
            token.getDeviceId()
        );
        agentValidator.validateHeartbeatRequest(request);
        return agentControllerService.heartbeat(
            token,
            device,
            requestToModelConverter.toSaveDeviceEndpointModels(
                device.getId(),
                request
            )
        );
    }

    @DoGet(URI_AGENT_PEERS)
    public AdminVpnAgentPeersResponse agentPeersGet(
        @RequestHeader(HEADER_NAME_DEVICE_TOKEN) String deviceToken,
        @RequestParam(value = "version", defaultValue = "-1") long version
    ) {
        VpnDeviceTokenModel token = agentValidator.validateDeviceToken(deviceToken);
        VpnDeviceModel device = agentValidator.validateAgentDevice(
            token.getDeviceId()
        );
        return agentControllerService.getPeers(token, device, version);
    }

    @DoPut(URI_AGENT_KEY)
    public ResponseEntity agentKeyPut(
        @RequestHeader(HEADER_NAME_DEVICE_TOKEN) String deviceToken,
        @RequestBody AdminVpnAgentKeyRequest request
    ) {
        VpnDeviceTokenModel token = agentValidator.validateDeviceToken(deviceToken);
        VpnDeviceModel device = agentValidator.validateAgentDevice(
            token.getDeviceId()
        );
        agentValidator.validateKeyRequest(request, device.getId());
        agentControllerService.updateDeviceKey(
            token,
            device,
            request.getPublicKey().trim()
        );
        return ResponseEntity.noContent();
    }

    @DoPost(URI_AGENT_TOKEN_RENEW)
    public AdminVpnAgentTokenResponse agentTokenRenewPost(
        @RequestHeader(HEADER_NAME_DEVICE_TOKEN) String deviceToken
    ) {
        VpnDeviceTokenModel token = agentValidator.validateDeviceToken(deviceToken);
        agentValidator.validateAgentDevice(token.getDeviceId());
        return agentControllerService.renewDeviceToken(token);
    }
}
