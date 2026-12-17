package com.speedemulator.admin.dto;

import java.time.LocalDateTime;

public record JwtClaims(
        Long accountId,
        String account,
        String machineCode,
        String sessionId,
        LocalDateTime expiresAt
) {
}
