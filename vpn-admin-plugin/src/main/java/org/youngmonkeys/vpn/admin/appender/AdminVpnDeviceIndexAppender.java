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

package org.youngmonkeys.vpn.admin.appender;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tvd12.ezyfox.bean.annotation.EzySingleton;
import com.tvd12.ezyfox.util.Next;
import org.youngmonkeys.vpn.admin.repo.AdminVpnDeviceRepository;
import org.youngmonkeys.vpn.entity.VpnDevice;
import org.youngmonkeys.ezyplatform.admin.appender.AdminLastUpdatedAtDataIndexAppender;
import org.youngmonkeys.ezyplatform.admin.service.AdminDataIndexService;
import org.youngmonkeys.ezyplatform.admin.service.AdminSettingService;
import org.youngmonkeys.ezyplatform.model.SaveDataKeywordModel;
import org.youngmonkeys.ezyplatform.pagination.LastUpdatedAtPageToken;
import org.youngmonkeys.ezyplatform.time.ClockProxy;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.tvd12.ezyfox.io.EzyLists.newArrayList;
import static com.tvd12.ezyfox.io.EzyStrings.isNotBlank;
import static org.youngmonkeys.ezyplatform.result.UpdatedAtValueResult.updatedAtOrNull;
import static org.youngmonkeys.ezyplatform.util.Keywords.toKeywords;
import static org.youngmonkeys.vpn.constant.VpnTableNames.TABLE_NAME_DEVICE;

@EzySingleton
public class AdminVpnDeviceIndexAppender
    extends AdminLastUpdatedAtDataIndexAppender<VpnDevice> {

    private final ClockProxy clock;
    private final AdminVpnDeviceRepository repository;

    public AdminVpnDeviceIndexAppender(
        ClockProxy clock,
        ObjectMapper objectMapper,
        AdminDataIndexService dataIndexService,
        AdminSettingService settingService,
        AdminVpnDeviceRepository repository
    ) {
        super(
            objectMapper,
            settingService,
            dataIndexService
        );
        this.clock = clock;
        this.repository = repository;
    }

    @Override
    protected Collection<SaveDataKeywordModel> extractKeywords(
        VpnDevice value
    ) {
        Set<String> keywords = new HashSet<>();
        long entityId = value.getId();
        keywords.add(String.valueOf(entityId));
        addKeywords(keywords, value.getName());
        addKeywords(keywords, value.getHostname());
        addKeywords(keywords, value.getIpv4Address());
        addKeywords(keywords, value.getOs());
        addKeywords(keywords, value.getTags());
        return newArrayList(keywords, it ->
            SaveDataKeywordModel.builder()
                .dataId(entityId)
                .keyword(it)
                .priority(it.length())
                .build()
        );
    }

    private void addKeywords(Set<String> keywords, String value) {
        if (isNotBlank(value)) {
            keywords.addAll(toKeywords(value));
        }
    }

    @Override
    protected List<VpnDevice> getValueList(
        LastUpdatedAtPageToken pageToken
    ) {
        return repository.findVpnDevicesByUpdatedAtAndIdPaginationAsc(
            pageToken.getUpdatedAt(),
            pageToken.getIdNumber(),
            Next.limit(pageToken.getLimit())
        );
    }

    @Override
    protected LocalDateTime extractLastUpdatedAt(VpnDevice value) {
        return value.getUpdatedAt();
    }

    @Override
    protected Object extractLastId(VpnDevice value) {
        return value.getId();
    }

    @Override
    protected LocalDateTime firstUpdatedAt() {
        return clock.nowDateTimeIfNull(
            updatedAtOrNull(repository.findFirstUpdatedAt())
        );
    }

    @Override
    protected String getIndexDataType() {
        return TABLE_NAME_DEVICE;
    }

    @Override
    protected String getAppenderNamePrefix() {
        return TABLE_NAME_DEVICE + "_index";
    }
}
