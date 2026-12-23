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

package org.youngmonkeys.vpn.admin.controller.decorator;

import org.youngmonkeys.ezyplatform.model.AdminNameModel;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.youngmonkeys.ezyplatform.constant.CommonConstants.ZERO_LONG;
import static org.youngmonkeys.ezyplatform.constant.CommonTableNames.TABLE_NAME_ADMIN;

public final class AdminVpnDecorators {

    private AdminVpnDecorators() {}

    public static <T> Set<Long> adminCreatorIds(
        List<T> models,
        Function<T, String> creatorTypeExtractor,
        ToLongFunction<T> creatorIdExtractor
    ) {
        return typedIds(models, TABLE_NAME_ADMIN, creatorTypeExtractor, creatorIdExtractor);
    }

    public static <T> Set<Long> typedIds(
        List<T> models,
        String type,
        Function<T, String> typeExtractor,
        ToLongFunction<T> idExtractor
    ) {
        return models
            .stream()
            .filter(it -> type.equals(typeExtractor.apply(it)))
            .map(idExtractor::applyAsLong)
            .filter(it -> it > ZERO_LONG)
            .collect(Collectors.toSet());
    }

    public static <T> Set<Long> positiveIds(
        Collection<T> models,
        ToLongFunction<T> idExtractor
    ) {
        return models
            .stream()
            .map(idExtractor::applyAsLong)
            .filter(it -> it > ZERO_LONG)
            .collect(Collectors.toSet());
    }

    public static Set<Long> positiveIds(long... ids) {
        return LongStream.of(ids)
            .filter(it -> it > ZERO_LONG)
            .boxed()
            .collect(Collectors.toSet());
    }

    public static AdminNameModel getCreatorAdmin(
        Map<Long, AdminNameModel> adminById,
        String creatorType,
        long creatorId
    ) {
        return TABLE_NAME_ADMIN.equals(creatorType)
            ? adminById.get(creatorId)
            : null;
    }
}
