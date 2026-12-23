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

package org.youngmonkeys.vpn.admin.controller.decorator;

import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import lombok.AllArgsConstructor;
import org.youngmonkeys.ezyplatform.model.PaginationModel;
import org.youngmonkeys.vpn.admin.converter.AdminVpnModelToResponseConverter;
import org.youngmonkeys.vpn.admin.response.AdminVpnDeviceResponse;
import org.youngmonkeys.vpn.admin.service.AdminVpnDeviceService;
import org.youngmonkeys.vpn.admin.service.AdminVpnSettingService;
import org.youngmonkeys.vpn.model.VpnDeviceModel;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.tvd12.ezyfox.io.EzyLists.newArrayList;

@EzySingleton
@AllArgsConstructor
public class AdminVpnDeviceModelDecorator {

    private final AdminVpnDeviceService deviceService;
    private final AdminVpnSettingService settingService;
    private final AdminVpnModelToResponseConverter modelToResponseConverter;

    public PaginationModel<AdminVpnDeviceResponse> decorateDevicePagination(
        PaginationModel<VpnDeviceModel> pagination
    ) {
        List<AdminVpnDeviceResponse> responses = decorateDevices(
            pagination.getItems()
        );
        Map<Long, AdminVpnDeviceResponse> responseById = new HashMap<>();
        for (AdminVpnDeviceResponse response : responses) {
            responseById.put(response.getId(), response);
        }
        return pagination.map(it -> responseById.get(it.getId()));
    }

    public List<AdminVpnDeviceResponse> decorateDevices(
        List<VpnDeviceModel> models
    ) {
        int offlineAfterSeconds = settingService.getDeviceOfflineAfterSeconds();
        return newArrayList(models, it ->
            modelToResponseConverter.toDeviceResponse(
                it,
                deviceService.isDeviceOnline(it, offlineAfterSeconds)
            )
        );
    }

    public AdminVpnDeviceResponse decorateDevice(
        VpnDeviceModel model
    ) {
        return decorateDevices(Collections.singletonList(model)).get(0);
    }
}
