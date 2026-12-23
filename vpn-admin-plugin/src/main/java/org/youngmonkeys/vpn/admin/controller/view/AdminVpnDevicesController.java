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
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnDeviceControllerService;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.youngmonkeys.ezyplatform.constant.CommonConstants.VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS;

@Authenticated
@Controller
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminVpnDevicesController {

    private final AdminVpnDeviceControllerService deviceControllerService;

    @DoGet("/devices")
    public View devicesGet() {
        return View.builder()
            .template("vpn/network/devices/list")
            .addVariable("deviceStatuses", VpnDeviceStatus.values())
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                messageKeys("", VpnDeviceStatus.values())
            )
            .appendValuesToVariable(
                VIEW_VARIABLE_ADDITIONAL_MESSAGE_KEYS,
                Arrays.asList("online", "offline")
            )
            .build();
    }

    @DoGet("/devices/{id}")
    public View devicesIdGet(
        @PathVariable long id
    ) {
        return newViewBuilder()
            .template("vpn/network/devices/details")
            .addVariable(
                "device",
                deviceControllerService.getDeviceById(id)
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
            .addVariable("currentParentTitle", "devices")
            .addVariable("currentParentURL", "/vpn/devices");
    }
}
