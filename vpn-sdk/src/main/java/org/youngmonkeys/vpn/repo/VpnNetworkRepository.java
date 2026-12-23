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
import com.tvd12.ezyfox.database.annotation.EzyQuery;
import org.youngmonkeys.vpn.entity.VpnNetwork;

public interface VpnNetworkRepository
    extends EzyDatabaseRepository<Long, VpnNetwork> {

    @EzyQuery(
        "SELECT e FROM VpnNetwork e " +
            "WHERE e.name = ?0"
    )
    VpnNetwork findByName(String name);

    @EzyQuery(
        "UPDATE VpnNetwork e " +
            "SET e.peerVersion = e.peerVersion + 1 " +
            "WHERE e.id = ?0"
    )
    int updatePeerVersionIncrementById(long id);
}
