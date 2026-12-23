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

import org.youngmonkeys.vpn.model.VpnEnrollmentKeyModel;
import org.youngmonkeys.ezyplatform.pagination.ComplexPaginationParameterConverter;
import org.youngmonkeys.ezyplatform.pagination.PaginationParameterConverter;

import java.util.Map;
import java.util.function.Function;

public class VpnEnrollmentKeyPaginationParameterConverter
    extends ComplexPaginationParameterConverter<
        String,
        VpnEnrollmentKeyModel
    > {

    public VpnEnrollmentKeyPaginationParameterConverter(
        PaginationParameterConverter converter
    ) {
        super(converter);
    }

    @Override
    protected void mapPaginationParametersToTypes(
        Map<String, Class<?>> map
    ) {
        map.put(
            VpnEnrollmentKeyPaginationSortOrder.ID_ASC.toString(),
            IdAscVpnEnrollmentKeyPaginationParameter.class
        );
        map.put(
            VpnEnrollmentKeyPaginationSortOrder.ID_DESC.toString(),
            IdDescVpnEnrollmentKeyPaginationParameter.class
        );
    }

    @Override
    protected void addPaginationParameterExtractors(
        Map<String, Function<VpnEnrollmentKeyModel, Object>> map
    ) {
        map.put(
            VpnEnrollmentKeyPaginationSortOrder.ID_ASC.toString(),
            model -> new IdAscVpnEnrollmentKeyPaginationParameter(
                model.getId()
            )
        );
        map.put(
            VpnEnrollmentKeyPaginationSortOrder.ID_DESC.toString(),
            model -> new IdDescVpnEnrollmentKeyPaginationParameter(
                model.getId()
            )
        );
    }
}
