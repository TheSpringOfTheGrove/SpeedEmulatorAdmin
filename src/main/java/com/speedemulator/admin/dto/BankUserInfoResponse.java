package com.speedemulator.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BankUserInfoResponse(
        Long id,
        Long bankCatalogId,
        String bankCode,
        String bankName,
        String bankCategory,
        String userCode,
        String accountName,
        String accountNo,
        String idNumber,
        String phoneNumber,
        String openBranch,
        BigDecimal balance,
        String loginPassword,
        String paymentPassword,
        String uShieldNo,
        String remark,
        LocalDateTime startDate,
        LocalDateTime endDate,
        String transactionType,
        String currency,
        String chapterCode,
        String chapterBranch,
        Boolean shouldPrintSeal,
        BigDecimal openingBalance,
        Boolean autoCalculateInterest,
        String sealImagePath,
        Boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
