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

package org.youngmonkeys.vpn.admin.constant;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class AdminVpnAgentUris {

    public static final String URI_AGENT_ME = "/agent/me";
    public static final String URI_AGENT_REGISTER = "/agent/register";
    public static final String URI_AGENT_ENROLL = "/agent/enroll";
    public static final String URI_AGENT_HEARTBEAT = "/agent/heartbeat";
    public static final String URI_AGENT_PEERS = "/agent/peers";
    public static final String URI_AGENT_KEY = "/agent/key";
    public static final String URI_AGENT_TOKEN_RENEW = "/agent/token/renew";
    public static final String API_URI_PREFIX = "/vpn/api/v1";
    public static final List<String> AUTO_PASS_URIS = Collections.unmodifiableList(
        Arrays.asList(
            URI_AGENT_ME,
            URI_AGENT_ENROLL,
            URI_AGENT_HEARTBEAT,
            URI_AGENT_PEERS,
            URI_AGENT_KEY,
            URI_AGENT_TOKEN_RENEW
        )
    );

    private AdminVpnAgentUris() {}
}
