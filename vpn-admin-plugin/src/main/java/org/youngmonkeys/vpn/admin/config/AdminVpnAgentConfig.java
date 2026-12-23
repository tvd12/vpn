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

package org.youngmonkeys.vpn.admin.config;

import com.tvd12.ezyfox.bean.EzyBeanConfig;
import com.tvd12.ezyfox.bean.annotation.EzyAutoBind;
import com.tvd12.ezyfox.bean.annotation.EzyConfigurationAfter;
import lombok.Setter;
import org.youngmonkeys.ezyplatform.admin.manager.AdminAutoPassUriTemplateManager;

import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.API_URI_PREFIX;
import static org.youngmonkeys.vpn.admin.constant.AdminVpnAgentUris.AUTO_PASS_URIS;

@Setter
@EzyConfigurationAfter
public class AdminVpnAgentConfig implements EzyBeanConfig {

    @EzyAutoBind
    private AdminAutoPassUriTemplateManager autoPassUriTemplateManager;

    @Override
    public void config() {
        for (String uri : AUTO_PASS_URIS) {
            autoPassUriTemplateManager.addAutoPassUriTemplates(
                API_URI_PREFIX + uri
            );
        }
    }
}
