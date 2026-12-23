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
import com.tvd12.ezyhttp.core.exception.HttpBadRequestException;
import com.tvd12.ezyhttp.core.exception.HttpForbiddenException;
import com.tvd12.ezyhttp.core.exception.HttpUnauthorizedException;
import lombok.AllArgsConstructor;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentEndpointRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentHeartbeatRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentKeyRequest;
import org.youngmonkeys.vpn.admin.request.AdminVpnAgentRegisterRequest;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceService;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceTokenService;
import org.youngmonkeys.vpn.admin.service.AdminVpnEnrollmentKeyService;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.entity.VpnEndpointType;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnDeviceTokenModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static java.util.Collections.singletonMap;
import static org.youngmonkeys.vpn.admin.validator.AdminVpnValidators.isOverLength;

@EzySingleton
@AllArgsConstructor
public class AdminVpnAgentValidator {

    private final AdminVpnDeviceService deviceService;
    private final AdminVpnDeviceTokenService deviceTokenService;
    private final AdminVpnEnrollmentKeyService enrollmentKeyService;

    private static final int PUBLIC_KEY_BYTES = 32;
    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_HOSTNAME_LENGTH = 255;
    private static final int MAX_SHORT_TEXT_LENGTH = 50;
    private static final int MAX_ENDPOINTS = 16;
    private static final int MAX_ADDRESS_LENGTH = 100;
    private static final long MAX_PORT = 65535;
    private static final Pattern IPV4_PATTERN = Pattern.compile(
        "^((25[0-5]|2[0-4]\\d|1?\\d?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1?\\d?\\d)$"
    );
    private static final Pattern IPV6_PATTERN = Pattern.compile(
        "^[0-9a-fA-F:.]*:[0-9a-fA-F:.]*$"
    );

    public VpnDeviceTokenModel validateDeviceToken(String token) {
        VpnDeviceTokenModel deviceToken = deviceTokenService
            .getValidDeviceToken(token);
        if (deviceToken == null) {
            throw new HttpUnauthorizedException(
                singletonMap("deviceToken", "invalid")
            );
        }
        return deviceToken;
    }

    public VpnDeviceModel validateAgentDevice(long deviceId) {
        VpnDeviceModel device = deviceService.getDeviceById(deviceId);
        if (device == null
            || VpnDeviceStatus.REVOKED.toString().equals(device.getStatus())
        ) {
            throw new HttpUnauthorizedException(
                singletonMap("device", "revoked")
            );
        }
        if (VpnDeviceStatus.DISABLED.toString().equals(device.getStatus())) {
            throw new HttpForbiddenException(
                singletonMap("device", "disabled")
            );
        }
        return device;
    }

    public void validateRegisterRequest(AdminVpnAgentRegisterRequest request) {
        Map<String, String> errors = new HashMap<>();
        if (isBlank(request.getName()) && isBlank(request.getHostname())) {
            errors.put("name", "required");
        } else if (isOverLength(request.getName(), MAX_NAME_LENGTH)
            || (isBlank(request.getName())
                && isOverLength(request.getHostname(), MAX_NAME_LENGTH))
        ) {
            errors.put("name", "tooLong");
        }
        if (isOverLength(request.getHostname(), MAX_HOSTNAME_LENGTH)) {
            errors.put("hostname", "tooLong");
        }
        if (isOverLength(request.getOs(), MAX_SHORT_TEXT_LENGTH)) {
            errors.put("os", "tooLong");
        }
        if (isOverLength(request.getAgentVersion(), MAX_SHORT_TEXT_LENGTH)) {
            errors.put("agentVersion", "tooLong");
        }
        String publicKey = request.getPublicKey();
        if (isBlank(publicKey)) {
            errors.put("publicKey", "required");
        } else if (!isValidPublicKey(publicKey.trim())) {
            errors.put("publicKey", "invalid");
        } else if (deviceService.getDeviceByPublicKey(publicKey.trim()) != null) {
            errors.put("publicKey", "duplicated");
        }
        if (!errors.isEmpty()) {
            throw new HttpBadRequestException(errors);
        }
    }

    public VpnEnrollmentKeyModel validateEnrollmentKey(String key) {
        VpnEnrollmentKeyModel enrollmentKey = enrollmentKeyService
            .getValidEnrollmentKey(key);
        if (enrollmentKey == null) {
            throw new HttpUnauthorizedException(
                singletonMap("enrollmentKey", "invalid")
            );
        }
        return enrollmentKey;
    }

    private static boolean isValidPublicKey(String publicKey) {
        try {
            return Base64.getDecoder().decode(publicKey).length == PUBLIC_KEY_BYTES;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public void validateHeartbeatRequest(AdminVpnAgentHeartbeatRequest request) {
        Map<String, String> errors = new HashMap<>();
        List<AdminVpnAgentEndpointRequest> endpoints = request.getEndpoints();
        if (endpoints.size() > MAX_ENDPOINTS) {
            errors.put("endpoints", "tooMany");
        }
        for (AdminVpnAgentEndpointRequest endpoint : endpoints) {
            if (endpoint == null) {
                errors.put("endpoints", "invalid");
                continue;
            }
            String type = endpoint.getEndpointType();
            if (isBlank(type)
                || (!VpnEndpointType.LOCAL.toString().equals(type.trim())
                && !VpnEndpointType.STUN.toString().equals(type.trim()))
            ) {
                errors.put("endpointType", "invalid");
            }
            if (!isValidIpAddress(endpoint.getAddress())) {
                errors.put("address", "invalid");
            }
            if (endpoint.getPort() <= 0 || endpoint.getPort() > MAX_PORT) {
                errors.put("port", "invalid");
            }
        }
        if (!errors.isEmpty()) {
            throw new HttpBadRequestException(errors);
        }
    }

    public void validateKeyRequest(AdminVpnAgentKeyRequest request, long deviceId) {
        String publicKey = request.getPublicKey();
        if (isBlank(publicKey)) {
            throw new HttpBadRequestException(singletonMap("publicKey", "required"));
        }
        if (!isValidPublicKey(publicKey.trim())) {
            throw new HttpBadRequestException(singletonMap("publicKey", "invalid"));
        }
        VpnDeviceModel existed = deviceService.getDeviceByPublicKey(publicKey.trim());
        if (existed != null && existed.getId() != deviceId) {
            throw new HttpBadRequestException(singletonMap("publicKey", "duplicated"));
        }
    }

    private static boolean isValidIpAddress(String address) {
        if (isBlank(address)) {
            return false;
        }
        String value = address.trim();
        if (value.length() > MAX_ADDRESS_LENGTH) {
            return false;
        }
        return IPV4_PATTERN.matcher(value).matches()
            || IPV6_PATTERN.matcher(value).matches();
    }
}
