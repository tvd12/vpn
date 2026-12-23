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

package org.youngmonkeys.vpn.pagination;

import com.tvd12.ezydata.database.query.EzyQueryConditionBuilder;
import com.tvd12.ezyfox.builder.EzyBuilder;

import static org.youngmonkeys.vpn.constant.VpnTableNames.TABLE_NAME_DEVICE;
import static org.youngmonkeys.vpn.util.VpnKeywords.toKeywordPrefix;

public class DefaultVpnDeviceFilter implements VpnDeviceFilter {
    public final Long networkId;
    public final String ownerType;
    public final Long ownerId;
    public final String status;
    public final String keywordPrefix;

    protected DefaultVpnDeviceFilter(Builder builder) {
        this.networkId = builder.networkId;
        this.ownerType = builder.ownerType;
        this.ownerId = builder.ownerId;
        this.status = builder.status;
        this.keywordPrefix = toKeywordPrefix(builder.keywordPrefix);
    }

    @Override
    public void decorateQueryStringBeforeWhere(
        StringBuilder queryString
    ) {
        if (keywordPrefix != null) {
            queryString.append(" INNER JOIN DataIndex k ON e.id = k.dataId");
        }
    }

    @Override
    public String matchingCondition() {
        EzyQueryConditionBuilder answer = new EzyQueryConditionBuilder();
        if (keywordPrefix != null) {
            answer.and("k.dataType = '" + TABLE_NAME_DEVICE + "'");
            answer.and("k.keyword LIKE CONCAT(:keywordPrefix, '%')");
        }
        if (networkId != null) {
            answer.and("e.networkId = :networkId");
        }
        if (ownerType != null) {
            answer.and("e.ownerType = :ownerType");
        }
        if (ownerId != null) {
            answer.and("e.ownerId = :ownerId");
        }
        if (status != null) {
            answer.and("e.status = :status");
        }
        return answer.build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder implements EzyBuilder<DefaultVpnDeviceFilter> {
        protected Long networkId;
        protected String ownerType;
        protected Long ownerId;
        protected String status;
        protected String keywordPrefix;

        public Builder networkId(Long networkId) {
            this.networkId = networkId;
            return this;
        }

        public Builder ownerType(String ownerType) {
            this.ownerType = ownerType;
            return this;
        }

        public Builder ownerId(Long ownerId) {
            this.ownerId = ownerId;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder keywordPrefix(String keywordPrefix) {
            this.keywordPrefix = keywordPrefix;
            return this;
        }

        @Override
        public DefaultVpnDeviceFilter build() {
            return new DefaultVpnDeviceFilter(this);
        }
    }
}
