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
import org.youngmonkeys.vpn.entity.VpnEnrollmentKey;

public interface VpnEnrollmentKeyRepository
    extends EzyDatabaseRepository<Long, VpnEnrollmentKey> {

    @EzyQuery(
        "SELECT e FROM VpnEnrollmentKey e " +
            "WHERE e.keyHash = ?0"
    )
    VpnEnrollmentKey findByKeyHash(String keyHash);

    @EzyQuery(
        "UPDATE VpnEnrollmentKey e " +
            "SET e.usedCount = e.usedCount + 1 " +
            "WHERE e.id = ?0 " +
            "AND (e.usageType = ?1 OR e.usedCount = 0)"
    )
    int updateUsedCountByIdAndUsable(
        long id,
        String reusableUsageType
    );
}
