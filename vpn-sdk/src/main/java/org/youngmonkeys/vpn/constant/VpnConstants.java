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

package org.youngmonkeys.vpn.constant;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class VpnConstants {

    public static final String SETTING_KEY_REQUIRE_DEVICE_APPROVAL =
        "vpn_require_device_approval";
    public static final String SETTING_KEY_DEVICE_OFFLINE_AFTER_SECONDS =
        "vpn_device_offline_after_seconds";
    public static final String SETTING_KEY_DEVICE_TOKEN_EXPIRATION_DAYS =
        "vpn_device_token_expiration_days";
    public static final String SETTING_KEY_POLL_INTERVAL_SECONDS =
        "vpn_poll_interval_seconds";
    public static final String SETTING_KEY_STUN_SERVERS =
        "vpn_stun_servers";
    public static final String SETTING_KEY_TUN_MTU =
        "vpn_tun_mtu";
    public static final int DEFAULT_DEVICE_OFFLINE_AFTER_SECONDS = 120;
    public static final int DEFAULT_DEVICE_TOKEN_EXPIRATION_DAYS = 365;
    public static final int DEFAULT_POLL_INTERVAL_SECONDS = 15;
    public static final int DEFAULT_TUN_MTU = 1420;
    public static final String DEFAULT_NETWORK_NAME = "default";
    public static final String DEFAULT_NETWORK_IPV4_CIDR = "100.64.0.0/10";
    public static final String DEVICE_TOKEN_PREFIX = "vpnd_";
    public static final String ENROLLMENT_KEY_PREFIX = "vpne_";
    public static final int ENROLLMENT_KEY_DISPLAY_LENGTH = 12;
    public static final String HEADER_NAME_ENROLLMENT_KEY = "X-Vpn-Enrollment-Key";
    public static final int MAX_IP_ALLOCATION_ATTEMPTS = 5;
    public static final String HEADER_NAME_DEVICE_TOKEN = "X-Vpn-Device-Token";
    public static final long DEVICE_TOKEN_TOUCH_INTERVAL_MILLIS = 60 * 1000L;
    public static final int DEVICE_TOKEN_RENEW_GRACE_HOURS = 24;
    public static final long DEVICE_LAST_SEEN_TOUCH_INTERVAL_MILLIS = 30 * 1000L;
    public static final String ALL_PORTS = "*";
    public static final List<String> DEFAULT_STUN_SERVERS =
        Collections.unmodifiableList(
            Arrays.asList(
                "stun.cloudflare.com:3478",
                "stun.l.google.com:19302"
            )
        );

    private VpnConstants() {}
}
