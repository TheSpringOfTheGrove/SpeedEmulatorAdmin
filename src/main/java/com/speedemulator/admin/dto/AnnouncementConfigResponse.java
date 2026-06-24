package com.speedemulator.admin.dto;

import java.time.LocalDateTime;

public record AnnouncementConfigResponse(
        String contactConfig,
        String announcementContent,
        LocalDateTime updatedAt
) {
}
