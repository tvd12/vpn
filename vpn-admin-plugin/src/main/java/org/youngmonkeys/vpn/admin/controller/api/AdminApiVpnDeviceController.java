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
import com.tvd12.ezyhttp.core.response.ResponseEntity;
import com.tvd12.ezyhttp.server.core.annotation.Api;
import com.tvd12.ezyhttp.server.core.annotation.Authenticated;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoGet;
import com.tvd12.ezyhttp.server.core.annotation.DoPut;
import com.tvd12.ezyhttp.server.core.annotation.PathVariable;
import com.tvd12.ezyhttp.server.core.annotation.RequestBody;
import com.tvd12.ezyhttp.server.core.annotation.RequestParam;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.admin.validator.AdminCommonValidator;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnDeviceControllerService;
import org.youngmonkeys.vpn.admin.converter.AdminVpnRequestToModelConverter;
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnDeviceRequest;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceResponse;
import org.youngmonkeys.vpn.admin.validator.AdminVpnDeviceValidator;
import org.youngmonkeys.vpn.pagination.DefaultVpnDeviceFilter;

import java.util.List;

import static org.youngmonkeys.ezyplatform.util.StringConverters.trimOrNull;

@Api
@Authenticated
@Controller("/api/v1")
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminApiVpnDeviceController {

    private final AdminCommonValidator commonValidator;
    private final AdminVpnDeviceValidator deviceValidator;
    private final AdminVpnDeviceControllerService deviceControllerService;
    private final AdminVpnRequestToModelConverter requestToModelConverter;

    @DoGet("/devices")
    public PaginationModel<AdminVpnDeviceResponse> devicesGet(
        @RequestParam(value = "keyword") String keyword,
        @RequestParam(value = "status") String status,
        @RequestParam(value = "sortOrder") String sortOrder,
        @RequestParam(value = "nextPageToken") String nextPageToken,
        @RequestParam(value = "prevPageToken") String prevPageToken,
        @RequestParam(value = "lastPage") boolean lastPage,
        @RequestParam(value = "limit", defaultValue = "30") int limit
    ) {
        commonValidator.validatePageSize(limit);
        return deviceControllerService.getDevicePagination(
            DefaultVpnDeviceFilter.builder()
                .keywordPrefix(trimOrNull(keyword))
                .status(trimOrNull(status))
                .build(),
            sortOrder,
            nextPageToken,
            prevPageToken,
            lastPage,
            limit
        );
    }

    @DoGet("/devices/{id}")
    public AdminVpnDeviceResponse devicesIdGet(
        @PathVariable long id
    ) {
        return deviceControllerService.getDeviceById(id);
    }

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
        return deviceControllerService.getDevicesByKeywordPrefix(
            keyword,
            limit
        );
    }

    @DoPut("/devices/{id}")
    public ResponseEntity devicesIdPut(
        @PathVariable long id,
        @RequestBody AdminSaveVpnDeviceRequest request
    ) {
        deviceValidator.validate(request);
        deviceControllerService.updateDevice(
            id,
            requestToModelConverter.toSaveDeviceModel(request)
        );
        return ResponseEntity.noContent();
    }

    @DoPut("/devices/{id}/approve")
    public ResponseEntity devicesIdApprovePut(
        @PathVariable long id
    ) {
        deviceControllerService.approveDevice(id);
        return ResponseEntity.noContent();
    }

    @DoPut("/devices/{id}/disable")
    public ResponseEntity devicesIdDisablePut(
        @PathVariable long id
    ) {
        deviceControllerService.disableDevice(id);
        return ResponseEntity.noContent();
    }

    @DoPut("/devices/{id}/revoke")
    public ResponseEntity devicesIdRevokePut(
        @PathVariable long id
    ) {
        deviceControllerService.revokeDevice(id);
        return ResponseEntity.noContent();
    }
}
