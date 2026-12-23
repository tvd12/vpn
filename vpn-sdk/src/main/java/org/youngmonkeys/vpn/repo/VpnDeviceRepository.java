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
import com.tvd12.ezyfox.util.Next;
import org.youngmonkeys.ezyplatform.result.UpdatedAtValueResult;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.vpn.result.VpnIpv4AddressResult;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static org.youngmonkeys.vpn.constant.VpnTableNames.TABLE_NAME_DEVICE;

public interface VpnDeviceRepository
    extends EzyDatabaseRepository<Long, VpnDevice> {

    @EzyQuery(
        "SELECT DISTINCT e FROM VpnDevice e " +
            "INNER JOIN DataIndex k ON k.dataId = e.id " +
            "WHERE k.dataType = '" + TABLE_NAME_DEVICE + "' " +
            "AND k.keyword LIKE CONCAT(?0, '%') " +
            "ORDER BY e.id DESC"
    )
    List<VpnDevice> findByKeywordPrefix(
        String keywordPrefix,
        Next next
    );

    @EzyQuery(
        "SELECT e FROM VpnDevice e " +
            "WHERE e.updatedAt > ?0 " +
            "OR (e.updatedAt = ?0 AND e.id > ?1) " +
            "ORDER BY e.updatedAt ASC, e.id ASC"
    )
    List<VpnDevice> findVpnDevicesByUpdatedAtAndIdPaginationAsc(
        LocalDateTime updatedAtInclusive,
        long idExclusive,
        Next next
    );

    @EzyQuery(
        "SELECT e.updatedAt FROM VpnDevice e " +
            "ORDER BY e.updatedAt ASC"
    )
    UpdatedAtValueResult findFirstUpdatedAt();

    @EzyQuery(
        "SELECT e FROM VpnDevice e " +
            "WHERE e.publicKey = ?0"
    )
    VpnDevice findByPublicKey(String publicKey);

    @EzyQuery(
        value = "SELECT e.ipv4Address FROM VpnDevice e " +
            "WHERE e.networkId = ?0",
        resultType = VpnIpv4AddressResult.class
    )
    List<VpnIpv4AddressResult> findIpv4AddressesByNetworkId(long networkId);

    @EzyQuery(
        "UPDATE VpnDevice e " +
            "SET e.status = ?2, e.updatedAt = ?3 " +
            "WHERE e.id = ?0 AND e.status IN ?1"
    )
    int updateStatusByIdAndStatusIn(
        long id,
        Collection<String> statuses,
        String newStatus,
        LocalDateTime updatedAt
    );

    @EzyQuery(
        "SELECT e FROM VpnDevice e " +
            "WHERE e.networkId = ?0 AND e.status = ?1"
    )
    List<VpnDevice> findByNetworkIdAndStatus(long networkId, String status);

    @EzyQuery(
        "UPDATE VpnDevice e " +
            "SET e.lastSeenAt = ?1 " +
            "WHERE e.id = ?0"
    )
    int updateLastSeenAtById(long id, LocalDateTime lastSeenAt);

    @EzyQuery(
        "UPDATE VpnDevice e " +
            "SET e.publicKey = ?1, e.keyUpdatedAt = ?2, e.updatedAt = ?2 " +
            "WHERE e.id = ?0"
    )
    int updatePublicKeyById(long id, String publicKey, LocalDateTime updatedAt);
}
