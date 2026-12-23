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

package org.youngmonkeys.vpn.admin.controller.service;

import com.tvd12.ezyhttp.server.core.annotation.Service;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.vpn.admin.controller.decorator.AdminVpnAccessRuleModelDecorator;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnAccessRulePaginationParameterConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnAccessRuleResponse;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnAccessRuleService;
import org.youngmonkeys.vpn.admin.service.AdminVpnAccessRuleService;
import org.youngmonkeys.vpn.admin.service.AdminVpnNetworkService;
import org.youngmonkeys.vpn.model.SaveVpnAccessRuleModel;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnAccessRuleFilter;

import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModelBySortOrder;

@Service
@AllArgsConstructor
public class AdminVpnAccessRuleControllerService {

    private final AdminVpnNetworkService networkService;
    private final AdminVpnAccessRuleService accessRuleService;
    private final AdminPaginationVpnAccessRuleService paginationService;
    private final AdminVpnAccessRulePaginationParameterConverter paginationParameterConverter;
    private final AdminVpnAccessRuleModelDecorator accessRuleModelDecorator;

    public PaginationModel<AdminVpnAccessRuleResponse> getAccessRulePagination(
        DefaultVpnAccessRuleFilter filter,
        String sortOrder,
        String nextPageToken,
        String prevPageToken,
        boolean lastPage,
        int limit
    ) {
        PaginationModel<VpnAccessRuleModel> pagination = getPaginationModelBySortOrder(
            paginationService,
            paginationParameterConverter,
            filter,
            sortOrder,
            nextPageToken,
            prevPageToken,
            lastPage,
            limit
        );
        return accessRuleModelDecorator.decorateAccessRulePagination(pagination);
    }

    public AdminVpnAccessRuleResponse getAccessRuleById(long accessRuleId) {
        return accessRuleModelDecorator.decorateAccessRule(
            accessRuleService.getAccessRuleByIdOrThrow(accessRuleId)
        );
    }

    public AdminVpnAccessRuleResponse addAccessRule(
        SaveVpnAccessRuleModel model
    ) {
        long networkId = model.getNetworkId() > 0
            ? model.getNetworkId()
            : networkService.getOrCreateDefaultNetwork().getId();
        long accessRuleId = accessRuleService.addAccessRule(
            model.toBuilder()
                .networkId(networkId)
                .build()
        );
        networkService.increasePeerVersion(networkId);
        return getAccessRuleById(accessRuleId);
    }

    public void updateAccessRule(
        long accessRuleId,
        SaveVpnAccessRuleModel model
    ) {
        VpnAccessRuleModel accessRule = accessRuleService
            .getAccessRuleByIdOrThrow(accessRuleId);
        accessRuleService.updateAccessRule(accessRuleId, model);
        networkService.increasePeerVersion(accessRule.getNetworkId());
    }

    public void deleteAccessRule(long accessRuleId) {
        VpnAccessRuleModel accessRule = accessRuleService
            .getAccessRuleByIdOrThrow(accessRuleId);
        accessRuleService.deleteAccessRule(accessRuleId);
        networkService.increasePeerVersion(accessRule.getNetworkId());
    }
}
