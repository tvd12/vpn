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
import org.youngmonkeys.vpn.admin.repo.AdminVpnAccessRuleRepository;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnAccessRulePaginationParameterConverter;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnAccessRuleService;
import org.youngmonkeys.vpn.entity.VpnAccessRule;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnAccessRuleFilter;
import org.youngmonkeys.vpn.pagination.VpnAccessRuleFilter;
import org.youngmonkeys.vpn.pagination.VpnAccessRulePaginationSortOrder;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.ezyplatform.test.IntegrationTest;

import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModel;

@EzySingleton
@AllArgsConstructor
public class AdminPaginationVpnAccessRuleServiceIT
    extends EzyLoggable
    implements IntegrationTest {

    private final AdminVpnAccessRuleRepository vpnAccessRuleRepository;
    private final AdminPaginationVpnAccessRuleService paginationVpnAccessRuleService;
    private final AdminVpnAccessRulePaginationParameterConverter
        paginationParameterConverter;

    @Override
    public void test() {
        getVpnAccessRuleOrderByIdAscTest();
        getVpnAccessRuleOrderByIdDescTest();
    }

    public void getVpnAccessRuleOrderByIdAscTest() {
        // given
        VpnAccessRuleFilter filter = DefaultVpnAccessRuleFilter
            .builder()
            .build();
        String actualNextPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnAccessRulePaginationSortOrder
                    .ID_ASC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnAccessRule entity = new InstanceRandom().randomObject(VpnAccessRule.class);
        vpnAccessRuleRepository.save(entity);
        PaginationModel<VpnAccessRuleModel> pagination = getPaginationModel(
            paginationVpnAccessRuleService,
            filter,
            actualNextPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnAccessRuleRepository.delete(entity.getId());
    }

    public void getVpnAccessRuleOrderByIdDescTest() {
        // given
        VpnAccessRuleFilter filter = DefaultVpnAccessRuleFilter
            .builder()
            .build();
        String actualPrevPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnAccessRulePaginationSortOrder
                    .ID_DESC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnAccessRule entity = new InstanceRandom().randomObject(VpnAccessRule.class);
        vpnAccessRuleRepository.save(entity);
        PaginationModel<VpnAccessRuleModel> pagination = getPaginationModel(
            paginationVpnAccessRuleService,
            filter,
            actualPrevPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnAccessRuleRepository.delete(entity.getId());
    }
}
