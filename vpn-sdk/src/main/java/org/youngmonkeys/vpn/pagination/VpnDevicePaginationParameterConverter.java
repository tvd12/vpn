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

import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.ezyplatform.pagination.ComplexPaginationParameterConverter;
import org.youngmonkeys.ezyplatform.pagination.PaginationParameterConverter;

import java.util.Map;
import java.util.function.Function;

public class VpnDevicePaginationParameterConverter
    extends ComplexPaginationParameterConverter<
        String,
        VpnDeviceModel
    > {

    public VpnDevicePaginationParameterConverter(
        PaginationParameterConverter converter
    ) {
        super(converter);
    }

    @Override
    protected void mapPaginationParametersToTypes(
        Map<String, Class<?>> map
    ) {
        map.put(
            VpnDevicePaginationSortOrder.ID_ASC.toString(),
            IdAscVpnDevicePaginationParameter.class
        );
        map.put(
            VpnDevicePaginationSortOrder.ID_DESC.toString(),
            IdDescVpnDevicePaginationParameter.class
        );
    }

    @Override
    protected void addPaginationParameterExtractors(
        Map<String, Function<VpnDeviceModel, Object>> map
    ) {
        map.put(
            VpnDevicePaginationSortOrder.ID_ASC.toString(),
            model -> new IdAscVpnDevicePaginationParameter(
                model.getId()
            )
        );
        map.put(
            VpnDevicePaginationSortOrder.ID_DESC.toString(),
            model -> new IdDescVpnDevicePaginationParameter(
                model.getId()
            )
        );
    }
}
