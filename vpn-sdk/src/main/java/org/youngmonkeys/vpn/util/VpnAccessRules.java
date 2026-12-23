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

package org.youngmonkeys.vpn.util;

import org.youngmonkeys.vpn.entity.VpnAccessRuleTargetType;
import org.youngmonkeys.vpn.model.VpnDeviceModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static com.tvd12.ezyfox.io.EzyStrings.isBlank;
import static org.youngmonkeys.vpn.constant.VpnConstants.ALL_PORTS;

public final class VpnAccessRules {

    private VpnAccessRules() {}

    public static Set<String> toTagSet(String tags) {
        if (isBlank(tags)) {
            return Collections.emptySet();
        }
        return Arrays.stream(tags.split(","))
            .map(String::trim)
            .filter(it -> !it.isEmpty())
            .map(it -> it.toLowerCase(Locale.ROOT))
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static boolean isTargetMatched(
        String targetType,
        String targetValue,
        VpnDeviceModel device,
        Set<String> deviceTags
    ) {
        if (VpnAccessRuleTargetType.ALL.toString().equals(targetType)) {
            return true;
        }
        if (isBlank(targetValue)) {
            return false;
        }
        String value = targetValue.trim();
        if (VpnAccessRuleTargetType.TAG.toString().equals(targetType)) {
            return deviceTags.contains(value.toLowerCase(Locale.ROOT));
        }
        if (VpnAccessRuleTargetType.DEVICE.toString().equals(targetType)) {
            return String.valueOf(device.getId()).equals(value);
        }
        return false;
    }

    public static boolean isAllPorts(String ports) {
        return isBlank(ports) || ALL_PORTS.equals(ports.trim());
    }

    public static List<String> mergePorts(Collection<String> portsList) {
        Set<String> answer = new LinkedHashSet<>();
        for (String ports : portsList) {
            if (isAllPorts(ports)) {
                return Collections.singletonList(ALL_PORTS);
            }
            for (String port : ports.split(",")) {
                String trimmed = port.trim();
                if (!trimmed.isEmpty()) {
                    answer.add(trimmed);
                }
            }
        }
        return new ArrayList<>(answer);
    }
}
