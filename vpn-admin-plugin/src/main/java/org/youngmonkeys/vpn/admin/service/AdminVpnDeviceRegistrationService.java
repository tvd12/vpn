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

package org.youngmonkeys.vpn.admin.service;

import com.tvd12.ezyhttp.server.core.annotation.Service;
import org.youngmonkeys.vpn.admin.converter.AdminVpnEntityToModelConverter;
import org.youngmonkeys.vpn.admin.converter.AdminVpnModelToEntityConverter;
import org.youngmonkeys.vpn.admin.repo.AdminVpnDeviceRepository;
import org.youngmonkeys.vpn.service.VpnDeviceRegistrationService;

@Service
public class AdminVpnDeviceRegistrationService
    extends VpnDeviceRegistrationService {

    public AdminVpnDeviceRegistrationService(
        AdminVpnDeviceRepository deviceRepository,
        AdminVpnDeviceService deviceService,
        AdminVpnDeviceTokenService deviceTokenService,
        AdminVpnEntityToModelConverter entityToModelConverter,
        AdminVpnModelToEntityConverter modelToEntityConverter
    ) {
        super(
            deviceRepository,
            deviceService,
            deviceTokenService,
            entityToModelConverter,
            modelToEntityConverter
        );
    }
}
