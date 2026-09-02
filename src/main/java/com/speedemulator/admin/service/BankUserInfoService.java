package com.speedemulator.admin.service;

import com.speedemulator.admin.dto.BankInfoDto;
import com.speedemulator.admin.dto.BankUserInfoRequest;
import com.speedemulator.admin.dto.BankUserInfoResponse;
import com.speedemulator.admin.dto.FrontLoginResponse;
import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.entity.BankUserInfo;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.BankUserInfoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BankUserInfoService {
    private final BankCatalogRepository bankCatalogRepository;
    private final BankUserInfoRepository bankUserInfoRepository;

    public BankUserInfoService(BankCatalogRepository bankCatalogRepository, BankUserInfoRepository bankUserInfoRepository) {
        this.bankCatalogRepository = bankCatalogRepository;
        this.bankUserInfoRepository = bankUserInfoRepository;
    }

    public List<BankUserInfo> listByBankCatalogId(Long bankCatalogId) {
        return bankUserInfoRepository.findByBankCatalogIdOrderByUserCodeAscIdAsc(bankCatalogId);
    }

    public Page<BankUserInfo> pageByBankCatalogId(Long bankCatalogId, Pageable pageable) {
        return bankUserInfoRepository.findByBankCatalogIdOrderByUserCodeAscIdAsc(bankCatalogId, pageable);
    }

    @Transactional
    public BankUserInfoResponse create(BankUserInfoRequest request, FrontLoginResponse session) {
        BankCatalog bank = resolveAuthorizedBank(request.getBankCode(), session);
        BankUserInfo entity = new BankUserInfo();
        apply(entity, request, bank);
        return toResponse(bankUserInfoRepository.saveAndFlush(entity));
    }

    @Transactional
    public BankUserInfoResponse update(Long id, BankUserInfoRequest request, FrontLoginResponse session) {
        BankUserInfo entity = bankUserInfoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("银行用户不存在"));
        String bankCode = request.getBankCode() == null || request.getBankCode().isBlank()
                ? entity.getBankCode()
                : request.getBankCode();
        BankCatalog bank = resolveAuthorizedBank(bankCode, session);
        apply(entity, request, bank);
        return toResponse(bankUserInfoRepository.saveAndFlush(entity));
    }

    public BankUserInfoResponse toResponse(BankUserInfo entity) {
        return new BankUserInfoResponse(
                entity.getId(),
                entity.getBankCatalogId(),
                entity.getBankCode(),
                entity.getBankName(),
                entity.getBankCategory(),
                entity.getUserCode(),
                entity.getAccountName(),
                entity.getAccountNo(),
                entity.getIdNumber(),
                entity.getPhoneNumber(),
                entity.getOpenBranch(),
                entity.getBalance(),
                entity.getLoginPassword(),
                entity.getPaymentPassword(),
                entity.getUShieldNo(),
                entity.getRemark(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getTransactionType(),
                entity.getCurrency(),
                entity.getChapterCode(),
                entity.getChapterBranch(),
                entity.getShouldPrintSeal(),
                entity.getOpeningBalance(),
                entity.getAutoCalculateInterest(),
                entity.getSealImagePath(),
                entity.getEnabled(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    private BankCatalog resolveAuthorizedBank(String bankCode, FrontLoginResponse session) {
        String normalizedCode = normalizeRequired(bankCode, "银行 Code 不能为空");
        BankCatalog bank = bankCatalogRepository.findByCode(normalizedCode)
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .orElseThrow(() -> new IllegalArgumentException("银行不存在或已停用"));

        if ("对公".equals(bank.getCategory()) && !session.canUseCorporateBank()) {
            throw new IllegalArgumentException("当前账号版本不支持对公银行");
        }

        boolean authorized = session.authorizedBanks().stream()
                .map(BankInfoDto::code)
                .anyMatch(code -> normalizedCode.equals(code));
        if (!authorized) {
            throw new IllegalArgumentException("当前账号未授权该银行");
        }
        return bank;
    }

    private static void apply(BankUserInfo entity, BankUserInfoRequest request, BankCatalog bank) {
        entity.setBankCatalogId(bank.getId());
        entity.setBankCode(bank.getCode());
        entity.setBankName(bank.getName());
        entity.setBankCategory(bank.getCategory());
        entity.setUserCode(normalize(request.getUserCode()));
        entity.setAccountName(normalizeRequired(request.getAccountName(), "户名不能为空"));
        entity.setAccountNo(normalizeRequired(request.getAccountNo(), "账号不能为空"));
        entity.setIdNumber(normalize(request.getIdNumber()));
        entity.setPhoneNumber(normalize(request.getPhoneNumber()));
        entity.setOpenBranch(normalize(request.getOpenBranch()));
        entity.setBalance(defaultMoney(request.getBalance()));
        entity.setLoginPassword(normalize(request.getLoginPassword()));
        entity.setPaymentPassword(normalize(request.getPaymentPassword()));
        entity.setUShieldNo(normalize(request.getUShieldNo()));
        entity.setRemark(normalize(request.getRemark()));
        entity.setStartDate(defaultStartDate(request.getStartDate()));
        entity.setEndDate(defaultEndDate(request.getEndDate()));
        entity.setTransactionType(normalize(request.getTransactionType()));
        entity.setCurrency(defaultText(request.getCurrency(), "RMB"));
        entity.setChapterCode(normalize(request.getChapterCode()));
        entity.setChapterBranch(normalize(request.getChapterBranch()));
        entity.setShouldPrintSeal(Boolean.TRUE.equals(request.getShouldPrintSeal()));
        entity.setOpeningBalance(defaultMoney(request.getOpeningBalance()));
        entity.setAutoCalculateInterest(Boolean.TRUE.equals(request.getAutoCalculateInterest()));
        entity.setSealImagePath(normalize(request.getSealImagePath()));
        entity.setEnabled(request.getEnabled() == null || Boolean.TRUE.equals(request.getEnabled()));
    }

    private static String normalizeRequired(String value, String message) {
        String normalized = normalize(value);
        if (normalized == null) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private static String defaultText(String value, String fallback) {
        String normalized = normalize(value);
        return normalized == null ? fallback : normalized;
    }

    private static BigDecimal defaultMoney(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static LocalDateTime defaultStartDate(LocalDateTime value) {
        return value == null ? LocalDateTime.now() : value;
    }

    private static LocalDateTime defaultEndDate(LocalDateTime value) {
        return value == null ? LocalDateTime.now().plusYears(1) : value;
    }
}
