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

public class DefaultVpnEnrollmentKeyFilter implements VpnEnrollmentKeyFilter {
    public final Long networkId;
    public final String status;

    protected DefaultVpnEnrollmentKeyFilter(Builder builder) {
        this.networkId = builder.networkId;
        this.status = builder.status;
    }

    @Override
    public String matchingCondition() {
        EzyQueryConditionBuilder answer = new EzyQueryConditionBuilder();
        if (networkId != null) {
            answer.and("e.networkId = :networkId");
        }
        if (status != null) {
            answer.and("e.status = :status");
        }
        return answer.build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder implements EzyBuilder<DefaultVpnEnrollmentKeyFilter> {
        protected Long networkId;
        protected String status;

        public Builder networkId(Long networkId) {
            this.networkId = networkId;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        @Override
        public DefaultVpnEnrollmentKeyFilter build() {
            return new DefaultVpnEnrollmentKeyFilter(this);
        }
    }
}
