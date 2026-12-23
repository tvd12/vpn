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
import com.tvd12.ezyhttp.server.core.annotation.DoGet;
import com.tvd12.ezyhttp.server.core.annotation.RequestParam;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.admin.validator.AdminCommonValidator;
import org.youngmonkeys.vpn.admin.converter.AdminVpnModelToResponseConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceResponse;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceService;

import java.util.List;

import static com.tvd12.ezyfox.io.EzyLists.newArrayList;

@Api
@Authenticated
@Controller("/api/v1")
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminApiVpnDeviceController {

    private final AdminVpnDeviceService deviceService;
    private final AdminCommonValidator commonValidator;
    private final AdminVpnModelToResponseConverter modelToResponseConverter;

    @Description("Search devices")
    @DoGet(
        value = "/devices/search",
        otherUris = "/devices/suggest"
    )
    public List<AdminVpnDeviceResponse> devicesSuggestGet(
        @RequestParam(value = "keyword") String keyword,
        @RequestParam(value = "limit", defaultValue = "12") int limit
    ) {
        commonValidator.validatePageSize(limit);
        return newArrayList(
            deviceService.getDevicesByKeywordPrefix(keyword, limit),
            modelToResponseConverter::toDeviceResponse
        );
    }
}
