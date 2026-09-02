package com.speedemulator.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public record FrontLoginResponse(
        String token,
        String tokenType,
        LocalDateTime expiresAt,
        Long accountId,
        String account,
        String displayName,
        String machineCode,
        String permissionPlan,
        String permissionName,
        boolean canUsePersonalBank,
        boolean canUseCorporateBank,
        boolean canUploadPdf,
        List<BankInfoDto> authorizedBanks
) {
}
