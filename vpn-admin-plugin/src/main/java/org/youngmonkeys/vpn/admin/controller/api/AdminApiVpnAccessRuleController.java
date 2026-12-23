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
import com.tvd12.ezyhttp.core.response.ResponseEntity;
import com.tvd12.ezyhttp.server.core.annotation.Api;
import com.tvd12.ezyhttp.server.core.annotation.Authenticated;
import com.tvd12.ezyhttp.server.core.annotation.Controller;
import com.tvd12.ezyhttp.server.core.annotation.DoDelete;
import com.tvd12.ezyhttp.server.core.annotation.DoGet;
import com.tvd12.ezyhttp.server.core.annotation.DoPost;
import com.tvd12.ezyhttp.server.core.annotation.DoPut;
import com.tvd12.ezyhttp.server.core.annotation.PathVariable;
import com.tvd12.ezyhttp.server.core.annotation.RequestBody;
import com.tvd12.ezyhttp.server.core.annotation.RequestParam;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.admin.validator.AdminCommonValidator;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.vpn.admin.controller.service.AdminVpnAccessRuleControllerService;
import org.youngmonkeys.vpn.admin.converter.AdminVpnRequestToModelConverter;
import org.youngmonkeys.vpn.admin.request.AdminSaveVpnAccessRuleRequest;
import org.youngmonkeys.vpn.admin.response.AdminVpnAccessRuleResponse;
import org.youngmonkeys.vpn.admin.validator.AdminVpnAccessRuleValidator;
import org.youngmonkeys.vpn.pagination.DefaultVpnAccessRuleFilter;

import static org.youngmonkeys.ezyplatform.util.StringConverters.trimOrNull;

@Api
@Authenticated
@Controller("/api/v1")
@EzyFeature("vpn_management")
@AllArgsConstructor
public class AdminApiVpnAccessRuleController {

    private final AdminCommonValidator commonValidator;
    private final AdminVpnAccessRuleValidator accessRuleValidator;
    private final AdminVpnAccessRuleControllerService accessRuleControllerService;
    private final AdminVpnRequestToModelConverter requestToModelConverter;

    @DoGet("/access-rules")
    public PaginationModel<AdminVpnAccessRuleResponse> accessRulesGet(
        @RequestParam(value = "status") String status,
        @RequestParam(value = "sortOrder") String sortOrder,
        @RequestParam(value = "nextPageToken") String nextPageToken,
        @RequestParam(value = "prevPageToken") String prevPageToken,
        @RequestParam(value = "lastPage") boolean lastPage,
        @RequestParam(value = "limit", defaultValue = "30") int limit
    ) {
        commonValidator.validatePageSize(limit);
        return accessRuleControllerService.getAccessRulePagination(
            DefaultVpnAccessRuleFilter.builder()
                .status(trimOrNull(status))
                .build(),
            sortOrder,
            nextPageToken,
            prevPageToken,
            lastPage,
            limit
        );
    }

    @DoGet("/access-rules/{id}")
    public AdminVpnAccessRuleResponse accessRulesIdGet(
        @PathVariable long id
    ) {
        return accessRuleControllerService.getAccessRuleById(id);
    }

    @DoPost("/access-rules/add")
    public AdminVpnAccessRuleResponse accessRulesAddPost(
        @RequestBody AdminSaveVpnAccessRuleRequest request
    ) {
        accessRuleValidator.validate(request);
        return accessRuleControllerService.addAccessRule(
            requestToModelConverter.toSaveAccessRuleModel(request)
        );
    }

    @DoPut("/access-rules/{id}")
    public ResponseEntity accessRulesIdPut(
        @PathVariable long id,
        @RequestBody AdminSaveVpnAccessRuleRequest request
    ) {
        accessRuleValidator.validate(request);
        accessRuleControllerService.updateAccessRule(
            id,
            requestToModelConverter.toSaveAccessRuleModel(request)
        );
        return ResponseEntity.noContent();
    }

    @DoDelete("/access-rules/{id}")
    public ResponseEntity accessRulesIdDelete(
        @PathVariable long id
    ) {
        accessRuleControllerService.deleteAccessRule(id);
        return ResponseEntity.noContent();
    }
}
