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
import org.youngmonkeys.vpn.entity.VpnDeviceToken;

import java.time.LocalDateTime;

public interface VpnDeviceTokenRepository
    extends EzyDatabaseRepository<Long, VpnDeviceToken> {

    @EzyQuery(
        "SELECT e FROM VpnDeviceToken e " +
            "WHERE e.tokenHash = ?0"
    )
    VpnDeviceToken findByTokenHash(String tokenHash);

    @EzyQuery(
        "UPDATE VpnDeviceToken e " +
            "SET e.lastUsedAt = ?1 " +
            "WHERE e.id = ?0"
    )
    void updateLastUsedAtById(
        long id,
        LocalDateTime lastUsedAt
    );

    @EzyQuery(
        "UPDATE VpnDeviceToken e " +
            "SET e.expiredAt = ?1, e.updatedAt = ?2 " +
            "WHERE e.id = ?0 AND e.expiredAt > ?1"
    )
    void updateExpiredAtByIdAndExpiredAtGt(
        long id,
        LocalDateTime expiredAt,
        LocalDateTime updatedAt
    );

    @EzyQuery(
        "UPDATE VpnDeviceToken e " +
            "SET e.status = ?2, e.updatedAt = ?3 " +
            "WHERE e.deviceId = ?0 AND e.status = ?1"
    )
    void updateStatusByDeviceIdAndStatus(
        long deviceId,
        String status,
        String newStatus,
        LocalDateTime updatedAt
    );
}
