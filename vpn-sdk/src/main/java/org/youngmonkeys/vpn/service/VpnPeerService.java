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

package org.youngmonkeys.vpn.service;

import org.youngmonkeys.ezyplatform.time.ClockProxy;
import org.youngmonkeys.vpn.entity.VpnAccessRuleStatus;
import org.youngmonkeys.vpn.entity.VpnDeviceStatus;
import org.youngmonkeys.vpn.model.VpnAccessRuleModel;
import org.youngmonkeys.vpn.model.VpnDeviceEndpointModel;
import org.youngmonkeys.vpn.model.VpnDeviceModel;
import org.youngmonkeys.vpn.model.VpnPeerModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.youngmonkeys.vpn.util.VpnAccessRules.isTargetMatched;
import static org.youngmonkeys.vpn.util.VpnAccessRules.mergePorts;
import static org.youngmonkeys.vpn.util.VpnAccessRules.toTagSet;

public class VpnPeerService {

    private final VpnDeviceService deviceService;
    private final VpnDeviceEndpointService deviceEndpointService;
    private final VpnAccessRuleService accessRuleService;
    private final ClockProxy clock;

    public VpnPeerService(
        VpnDeviceService deviceService,
        VpnDeviceEndpointService deviceEndpointService,
        VpnAccessRuleService accessRuleService,
        ClockProxy clock
    ) {
        this.deviceService = deviceService;
        this.deviceEndpointService = deviceEndpointService;
        this.accessRuleService = accessRuleService;
        this.clock = clock;
    }

    public List<VpnPeerModel> getPeers(
        VpnDeviceModel device,
        int offlineAfterSeconds
    ) {
        if (!VpnDeviceStatus.ACTIVE.toString().equals(device.getStatus())) {
            return Collections.emptyList();
        }
        List<VpnAccessRuleModel> rules = accessRuleService
            .getAccessRulesByNetworkIdAndStatus(
                device.getNetworkId(),
                VpnAccessRuleStatus.ACTIVE.toString()
            );
        if (rules.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> deviceTags = toTagSet(device.getTags());
        List<VpnDeviceModel> candidates = deviceService
            .getDevicesByNetworkIdAndStatus(
                device.getNetworkId(),
                VpnDeviceStatus.ACTIVE.toString()
            );
        Map<Long, VpnPeerModel.VpnPeerModelBuilder> builderByPeerId =
            new LinkedHashMap<>();
        for (VpnDeviceModel peer : candidates) {
            if (peer.getId() == device.getId()) {
                continue;
            }
            Set<String> peerTags = toTagSet(peer.getTags());
            List<String> outboundPorts = new ArrayList<>();
            List<String> inboundPorts = new ArrayList<>();
            for (VpnAccessRuleModel rule : rules) {
                if (isRuleMatched(rule, device, deviceTags, peer, peerTags)) {
                    outboundPorts.add(rule.getPorts());
                }
                if (isRuleMatched(rule, peer, peerTags, device, deviceTags)) {
                    inboundPorts.add(rule.getPorts());
                }
            }
            if (outboundPorts.isEmpty() && inboundPorts.isEmpty()) {
                continue;
            }
            builderByPeerId.put(
                peer.getId(),
                VpnPeerModel.builder()
                    .device(peer)
                    .online(isOnline(peer, offlineAfterSeconds))
                    .outboundPorts(mergePorts(outboundPorts))
                    .inboundPorts(mergePorts(inboundPorts))
            );
        }
        return buildPeersWithEndpoints(builderByPeerId);
    }

    private List<VpnPeerModel> buildPeersWithEndpoints(
        Map<Long, VpnPeerModel.VpnPeerModelBuilder> builderByPeerId
    ) {
        Map<Long, List<VpnDeviceEndpointModel>> endpointsByDeviceId =
            deviceEndpointService.getDeviceEndpointsMapByDeviceIds(
                builderByPeerId.keySet()
            );
        return builderByPeerId.entrySet()
            .stream()
            .map(it -> it.getValue()
                .endpoints(
                    endpointsByDeviceId.getOrDefault(
                        it.getKey(),
                        Collections.emptyList()
                    )
                )
                .build()
            )
            .collect(Collectors.toList());
    }

    private boolean isOnline(VpnDeviceModel device, int offlineAfterSeconds) {
        long now = clock.toTimestamp(clock.nowDateTime());
        return device.getLastSeenAt() > 0
            && now - device.getLastSeenAt() <= offlineAfterSeconds * 1000L;
    }

    private static boolean isRuleMatched(
        VpnAccessRuleModel rule,
        VpnDeviceModel source,
        Set<String> sourceTags,
        VpnDeviceModel destination,
        Set<String> destinationTags
    ) {
        return isTargetMatched(
            rule.getSourceType(),
            rule.getSourceValue(),
            source,
            sourceTags
        ) && isTargetMatched(
            rule.getDestinationType(),
            rule.getDestinationValue(),
            destination,
            destinationTags
        );
    }
}
