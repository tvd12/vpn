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

package org.youngmonkeys.vpn.admin.it.service;

import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import com.tvd12.ezyfox.util.EzyLoggable;
import com.tvd12.test.assertion.Asserts;
import com.tvd12.test.util.RandomUtil;
import lombok.AllArgsConstructor;
import org.youngmonkeys.devtools.InstanceRandom;
import org.youngmonkeys.vpn.admin.repo.AdminVpnEnrollmentKeyRepository;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnEnrollmentKeyPaginationParameterConverter;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnEnrollmentKeyService;
import org.youngmonkeys.vpn.entity.VpnEnrollmentKey;
import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnEnrollmentKeyFilter;
import org.youngmonkeys.vpn.pagination.VpnEnrollmentKeyFilter;
import org.youngmonkeys.vpn.pagination.VpnEnrollmentKeyPaginationSortOrder;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.ezyplatform.test.IntegrationTest;

import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModel;

@EzySingleton
@AllArgsConstructor
public class AdminPaginationVpnEnrollmentKeyServiceIT
    extends EzyLoggable
    implements IntegrationTest {

    private final AdminVpnEnrollmentKeyRepository vpnEnrollmentKeyRepository;
    private final AdminPaginationVpnEnrollmentKeyService paginationVpnEnrollmentKeyService;
    private final AdminVpnEnrollmentKeyPaginationParameterConverter
        paginationParameterConverter;

    @Override
    public void test() {
        getVpnEnrollmentKeyOrderByIdAscTest();
        getVpnEnrollmentKeyOrderByIdDescTest();
    }

    public void getVpnEnrollmentKeyOrderByIdAscTest() {
        // given
        VpnEnrollmentKeyFilter filter = DefaultVpnEnrollmentKeyFilter
            .builder()
            .build();
        String actualNextPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnEnrollmentKeyPaginationSortOrder
                    .ID_ASC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnEnrollmentKey entity = new InstanceRandom().randomObject(VpnEnrollmentKey.class);
        vpnEnrollmentKeyRepository.save(entity);
        PaginationModel<VpnEnrollmentKeyModel> pagination = getPaginationModel(
            paginationVpnEnrollmentKeyService,
            filter,
            actualNextPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnEnrollmentKeyRepository.delete(entity.getId());
    }

    public void getVpnEnrollmentKeyOrderByIdDescTest() {
        // given
        VpnEnrollmentKeyFilter filter = DefaultVpnEnrollmentKeyFilter
            .builder()
            .build();
        String actualPrevPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnEnrollmentKeyPaginationSortOrder
                    .ID_DESC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnEnrollmentKey entity = new InstanceRandom().randomObject(VpnEnrollmentKey.class);
        vpnEnrollmentKeyRepository.save(entity);
        PaginationModel<VpnEnrollmentKeyModel> pagination = getPaginationModel(
            paginationVpnEnrollmentKeyService,
            filter,
            actualPrevPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnEnrollmentKeyRepository.delete(entity.getId());
    }
}
