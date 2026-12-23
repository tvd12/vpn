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

import java.util.Set;

public final class VpnIpv4s {

    private static final int IPV4_BITS = 32;
    private static final int OCTET_BITS = 8;
    private static final int OCTET_COUNT = 4;
    private static final long OCTET_MASK = 0xFFL;
    private static final long ADDRESS_MASK = 0xFFFFFFFFL;

    private VpnIpv4s() {}

    public static long toLong(String address) {
        String[] octets = address.trim().split("\\.");
        if (octets.length != OCTET_COUNT) {
            throw new IllegalArgumentException("invalid ipv4: " + address);
        }
        long answer = 0;
        for (String octet : octets) {
            int value = Integer.parseInt(octet);
            if (value < 0 || value > OCTET_MASK) {
                throw new IllegalArgumentException("invalid ipv4: " + address);
            }
            answer = (answer << OCTET_BITS) | value;
        }
        return answer;
    }

    public static String toAddress(long value) {
        StringBuilder builder = new StringBuilder();
        for (int i = OCTET_COUNT - 1; i >= 0; --i) {
            builder.append((value >> (i * OCTET_BITS)) & OCTET_MASK);
            if (i > 0) {
                builder.append('.');
            }
        }
        return builder.toString();
    }

    public static String findFirstFreeAddress(
        String cidr,
        Set<String> usedAddresses
    ) {
        String[] parts = cidr.trim().split("/");
        int prefixLength = Integer.parseInt(parts[1]);
        long hostCount = 1L << (IPV4_BITS - prefixLength);
        long mask = (ADDRESS_MASK << (IPV4_BITS - prefixLength)) & ADDRESS_MASK;
        long network = toLong(parts[0]) & mask;
        for (long i = 1; i < hostCount - 1; ++i) {
            long value = network + i;
            long lastOctet = value & OCTET_MASK;
            if (lastOctet == 0 || lastOctet == OCTET_MASK) {
                continue;
            }
            String address = toAddress(value);
            if (!usedAddresses.contains(address)) {
                return address;
            }
        }
        return null;
    }
}
