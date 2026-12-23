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
import org.youngmonkeys.vpn.admin.controller.decorator.AdminVpnEnrollmentKeyModelDecorator;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnEnrollmentKeyPaginationParameterConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnCreatedEnrollmentKeyResponse;
import org.youngmonkeys.vpn.admin.response.AdminVpnEnrollmentKeyResponse;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnEnrollmentKeyService;
import org.youngmonkeys.vpn.admin.service.AdminVpnEnrollmentKeyService;
import org.youngmonkeys.vpn.admin.service.AdminVpnNetworkService;
import org.youngmonkeys.vpn.model.SaveVpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnEnrollmentKeyFilter;

import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModelBySortOrder;

@Service
@AllArgsConstructor
public class AdminVpnEnrollmentKeyControllerService {

    private final AdminVpnNetworkService networkService;
    private final AdminVpnEnrollmentKeyService enrollmentKeyService;
    private final AdminPaginationVpnEnrollmentKeyService paginationService;
    private final AdminVpnEnrollmentKeyPaginationParameterConverter paginationParameterConverter;
    private final AdminVpnEnrollmentKeyModelDecorator enrollmentKeyModelDecorator;

    public PaginationModel<AdminVpnEnrollmentKeyResponse> getEnrollmentKeyPagination(
        DefaultVpnEnrollmentKeyFilter filter,
        String sortOrder,
        String nextPageToken,
        String prevPageToken,
        boolean lastPage,
        int limit
    ) {
        PaginationModel<VpnEnrollmentKeyModel> pagination = getPaginationModelBySortOrder(
            paginationService,
            paginationParameterConverter,
            filter,
            sortOrder,
            nextPageToken,
            prevPageToken,
            lastPage,
            limit
        );
        return enrollmentKeyModelDecorator.decorateEnrollmentKeyPagination(pagination);
    }

    public AdminVpnEnrollmentKeyResponse getEnrollmentKeyById(long enrollmentKeyId) {
        return enrollmentKeyModelDecorator.decorateEnrollmentKey(
            enrollmentKeyService.getEnrollmentKeyByIdOrThrow(enrollmentKeyId)
        );
    }

    public AdminVpnCreatedEnrollmentKeyResponse addEnrollmentKey(
        SaveVpnEnrollmentKeyModel model
    ) {
        long networkId = model.getNetworkId() > 0
            ? model.getNetworkId()
            : networkService.getOrCreateDefaultNetwork().getId();
        return enrollmentKeyModelDecorator.decorateCreatedEnrollmentKey(
            enrollmentKeyService.createEnrollmentKey(
                model.toBuilder()
                    .networkId(networkId)
                    .build()
            )
        );
    }

    public void updateEnrollmentKey(
        long enrollmentKeyId,
        SaveVpnEnrollmentKeyModel model
    ) {
        enrollmentKeyService.updateEnrollmentKey(enrollmentKeyId, model);
    }

    public void deleteEnrollmentKey(long enrollmentKeyId) {
        enrollmentKeyService.getEnrollmentKeyByIdOrThrow(enrollmentKeyId);
        enrollmentKeyService.deleteEnrollmentKey(enrollmentKeyId);
    }
}
