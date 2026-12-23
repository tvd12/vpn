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

package org.youngmonkeys.vpn.repo;

import com.tvd12.ezydata.database.EzyDatabaseRepository;
import com.tvd12.ezydata.database.annotation.EzyQuery;
import org.youngmonkeys.vpn.entity.VpnDeviceEndpoint;

import java.util.Collection;
import java.util.List;

public interface VpnDeviceEndpointRepository
    extends EzyDatabaseRepository<Long, VpnDeviceEndpoint> {

    @EzyQuery(
        "SELECT e FROM VpnDeviceEndpoint e " +
            "WHERE e.deviceId = ?0"
    )
    List<VpnDeviceEndpoint> findByDeviceId(long deviceId);

    @EzyQuery(
        "SELECT e FROM VpnDeviceEndpoint e " +
            "WHERE e.deviceId IN ?0"
    )
    List<VpnDeviceEndpoint> findByDeviceIdIn(Collection<Long> deviceIds);
}
