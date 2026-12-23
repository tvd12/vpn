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

CREATE TABLE IF NOT EXISTS `vpn_networks` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `name` varchar(120) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `ipv4_cidr` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `ipv6_cidr` varchar(60) COLLATE utf8mb4_unicode_520_ci NULL,
    `peer_version` bigint NOT NULL DEFAULT 0,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `key_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;

CREATE TABLE IF NOT EXISTS `vpn_devices` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `network_id` bigint unsigned NOT NULL DEFAULT 0,
    `owner_type` varchar(120) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `owner_id` bigint unsigned NOT NULL DEFAULT 0,
    `name` varchar(120) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `hostname` varchar(255) COLLATE utf8mb4_unicode_520_ci NULL,
    `os` varchar(50) COLLATE utf8mb4_unicode_520_ci NULL,
    `agent_version` varchar(50) COLLATE utf8mb4_unicode_520_ci NULL,
    `public_key` varchar(64) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `ipv4_address` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `ipv6_address` varchar(60) COLLATE utf8mb4_unicode_520_ci NULL,
    `tags` varchar(500) COLLATE utf8mb4_unicode_520_ci NULL,
    `last_seen_at` datetime NULL,
    `key_updated_at` datetime NULL,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `key_public_key` (`public_key`),
    UNIQUE KEY `key_network_id_ipv4_address` (`network_id`, `ipv4_address`),
    INDEX `index_network_id_status_id` (`network_id`, `status`, `id`),
    INDEX `index_owner_type_owner_id_status_id` (`owner_type`, `owner_id`, `status`, `id`),
    INDEX `index_updated_at_id` (`updated_at`, `id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;

CREATE TABLE IF NOT EXISTS `vpn_device_endpoints` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `device_id` bigint unsigned NOT NULL DEFAULT 0,
    `endpoint_type` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `address` varchar(100) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `port` bigint NOT NULL DEFAULT 0,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `key_device_id_endpoint_type_address_port` (`device_id`, `endpoint_type`, `address`, `port`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;

CREATE TABLE IF NOT EXISTS `vpn_device_tokens` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `device_id` bigint unsigned NOT NULL DEFAULT 0,
    `token_hash` varchar(128) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `expired_at` datetime NOT NULL,
    `last_used_at` datetime NULL,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `key_token_hash` (`token_hash`),
    INDEX `index_device_id_status_id` (`device_id`, `status`, `id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;

CREATE TABLE IF NOT EXISTS `vpn_access_rules` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `network_id` bigint unsigned NOT NULL DEFAULT 0,
    `name` varchar(120) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `source_type` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT 'ALL',
    `source_value` varchar(255) COLLATE utf8mb4_unicode_520_ci NULL,
    `destination_type` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT 'ALL',
    `destination_value` varchar(255) COLLATE utf8mb4_unicode_520_ci NULL,
    `ports` varchar(255) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `priority` bigint NOT NULL DEFAULT 0,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    INDEX `index_network_id_status_priority_id` (`network_id`, `status`, `priority`, `id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;

CREATE TABLE IF NOT EXISTS `vpn_enrollment_keys` (
    `id` bigint unsigned NOT NULL AUTO_INCREMENT,
    `network_id` bigint unsigned NOT NULL DEFAULT 0,
    `name` varchar(120) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `key_hash` varchar(128) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `key_prefix` varchar(20) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT '',
    `usage_type` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL DEFAULT 'ONE_TIME',
    `tags` varchar(500) COLLATE utf8mb4_unicode_520_ci NULL,
    `used_count` bigint NOT NULL DEFAULT 0,
    `expired_at` datetime NULL,
    `status` varchar(50) COLLATE utf8mb4_unicode_520_ci NOT NULL,
    `created_at` datetime NOT NULL,
    `updated_at` datetime NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `key_key_hash` (`key_hash`),
    INDEX `index_network_id_status_id` (`network_id`, `status`, `id`)
) ENGINE=InnoDB AUTO_INCREMENT=1 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_520_ci;
