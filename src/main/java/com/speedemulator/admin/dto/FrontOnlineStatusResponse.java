package com.speedemulator.admin.dto;

import java.time.LocalDateTime;

public record FrontOnlineStatusResponse(
        Long accountId,
        String account,
        boolean online,
        LocalDateTime lastHeartbeatAt,
        LocalDateTime accountExpiresAt,
        long offlineAfterSeconds
) {
}
