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

package org.youngmonkeys.vpn.service;

import org.youngmonkeys.vpn.converter.VpnEntityToModelConverter;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKey;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.pagination.VpnEnrollmentKeyFilter;
import org.youngmonkeys.vpn.pagination.VpnEnrollmentKeyPaginationParameter;
import org.youngmonkeys.vpn.pagination.VpnEnrollmentKeyPaginationParameterConverter;
import org.youngmonkeys.vpn.pagination.IdDescVpnEnrollmentKeyPaginationParameter;
import org.youngmonkeys.vpn.repo.PaginationVpnEnrollmentKeyRepository;
import org.youngmonkeys.ezyplatform.service.CommonPaginationService;

public class PaginationVpnEnrollmentKeyService extends CommonPaginationService<
    VpnEnrollmentKeyModel,
    VpnEnrollmentKeyFilter,
    VpnEnrollmentKeyPaginationParameter,
    Long,
    VpnEnrollmentKey> {

    private final VpnEntityToModelConverter entityToModelConverter;

    public PaginationVpnEnrollmentKeyService(
        PaginationVpnEnrollmentKeyRepository repository,
        VpnEntityToModelConverter entityToModelConverter,
        VpnEnrollmentKeyPaginationParameterConverter paginationParameterConverter
    ) {
        super(repository, paginationParameterConverter);
        this.entityToModelConverter = entityToModelConverter;
    }

    @Override
    protected VpnEnrollmentKeyModel convertEntity(VpnEnrollmentKey entity) {
        return entityToModelConverter.toModel(entity);
    }

    @Override
    protected VpnEnrollmentKeyPaginationParameter defaultPaginationParameter() {
        return new IdDescVpnEnrollmentKeyPaginationParameter();
    }
}
