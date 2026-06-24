package com.speedemulator.admin.service;

import com.speedemulator.admin.dto.AnnouncementConfigResponse;
import com.speedemulator.admin.entity.AnnouncementConfig;
import com.speedemulator.admin.repository.AnnouncementConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementConfigService {
    private static final String DEFAULT_CONTACT_CONFIG = """
            客服联系方式
            QQ号：3983647435
            没加好友的加下QQ好友，有问题或者高低配文字咨询客服。
            """;

    private static final String DEFAULT_ANNOUNCEMENT_CONTENT = """
            在现有的12+APP的基础下，近期将推出成都、成都农商，广西北部湾，桂林银行，建行对公APP，有需要合作的客户，QQ客服联系。价格亲民，质量稳定！
            """;

    private final AnnouncementConfigRepository announcementConfigRepository;

    public AnnouncementConfigService(AnnouncementConfigRepository announcementConfigRepository) {
        this.announcementConfigRepository = announcementConfigRepository;
    }

    @Transactional
    public AnnouncementConfig getOrCreate() {
        return announcementConfigRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> {
                    AnnouncementConfig config = new AnnouncementConfig();
                    config.setContactConfig(DEFAULT_CONTACT_CONFIG.strip());
                    config.setAnnouncementContent(DEFAULT_ANNOUNCEMENT_CONTENT.strip());
                    return announcementConfigRepository.saveAndFlush(config);
                });
    }

    @Transactional
    public AnnouncementConfig update(String contactConfig, String announcementContent) {
        AnnouncementConfig config = getOrCreate();
        config.setContactConfig(normalize(contactConfig));
        config.setAnnouncementContent(normalize(announcementContent));
        return announcementConfigRepository.saveAndFlush(config);
    }

    public AnnouncementConfigResponse toResponse(AnnouncementConfig config) {
        return new AnnouncementConfigResponse(
                config.getContactConfig(),
                config.getAnnouncementContent(),
                config.getUpdatedAt());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
