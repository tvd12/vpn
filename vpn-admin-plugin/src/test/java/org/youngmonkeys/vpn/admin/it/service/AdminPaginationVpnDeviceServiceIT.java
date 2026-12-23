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
import org.youngmonkeys.vpn.admin.repo.AdminVpnDeviceRepository;
import org.youngmonkeys.vpn.admin.pagination.AdminVpnDevicePaginationParameterConverter;
import org.youngmonkeys.vpn.admin.service.AdminPaginationVpnDeviceService;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.pagination.DefaultVpnDeviceFilter;
import org.youngmonkeys.vpn.pagination.VpnDeviceFilter;
import org.youngmonkeys.vpn.pagination.VpnDevicePaginationSortOrder;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.ezyplatform.test.IntegrationTest;

import static org.youngmonkeys.ezyplatform.pagination.PaginationModelFetchers.getPaginationModel;

@EzySingleton
@AllArgsConstructor
public class AdminPaginationVpnDeviceServiceIT
    extends EzyLoggable
    implements IntegrationTest {

    private final AdminVpnDeviceRepository vpnDeviceRepository;
    private final AdminPaginationVpnDeviceService paginationVpnDeviceService;
    private final AdminVpnDevicePaginationParameterConverter
        paginationParameterConverter;

    @Override
    public void test() {
        getVpnDeviceOrderByIdAscTest();
        getVpnDeviceOrderByIdDescTest();
    }

    public void getVpnDeviceOrderByIdAscTest() {
        // given
        VpnDeviceFilter filter = DefaultVpnDeviceFilter
            .builder()
            .build();
        String actualNextPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnDevicePaginationSortOrder
                    .ID_ASC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnDevice entity = new InstanceRandom().randomObject(VpnDevice.class);
        vpnDeviceRepository.save(entity);
        PaginationModel<VpnDeviceModel> pagination = getPaginationModel(
            paginationVpnDeviceService,
            filter,
            actualNextPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnDeviceRepository.delete(entity.getId());
    }

    public void getVpnDeviceOrderByIdDescTest() {
        // given
        VpnDeviceFilter filter = DefaultVpnDeviceFilter
            .builder()
            .build();
        String actualPrevPageToken = paginationParameterConverter
            .getDefaultPageToken(
                VpnDevicePaginationSortOrder
                    .ID_DESC
                    .toString()
            );
        int limit = RandomUtil.randomSmallInt() + 1;

        // when
        VpnDevice entity = new InstanceRandom().randomObject(VpnDevice.class);
        vpnDeviceRepository.save(entity);
        PaginationModel<VpnDeviceModel> pagination = getPaginationModel(
            paginationVpnDeviceService,
            filter,
            actualPrevPageToken,
            null,
            false,
            limit
        );

        // then
        Asserts.assertTrue(pagination.getCount() > 0);
        vpnDeviceRepository.delete(entity.getId());
    }
}
