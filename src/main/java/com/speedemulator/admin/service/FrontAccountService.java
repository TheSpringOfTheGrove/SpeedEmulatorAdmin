package com.speedemulator.admin.service;

import com.speedemulator.admin.entity.FrontAccount;
import com.speedemulator.admin.entity.FrontPermissionPlan;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FrontAccountService {
    private final FrontAccountRepository frontAccountRepository;
    private final BankCatalogRepository bankCatalogRepository;
    private final PasswordService passwordService;

    public FrontAccountService(
            FrontAccountRepository frontAccountRepository,
            BankCatalogRepository bankCatalogRepository,
            PasswordService passwordService) {
        this.frontAccountRepository = frontAccountRepository;
        this.bankCatalogRepository = bankCatalogRepository;
        this.passwordService = passwordService;
    }

    public List<FrontAccount> listAccounts() {
        return searchAccounts(null, "ALL", "ALL");
    }

    public List<FrontAccount> searchAccounts(String keyword, String enabledFilter, String bindingFilter) {
        return searchAccounts(keyword, enabledFilter, bindingFilter, Pageable.unpaged()).getContent();
    }

    public Page<FrontAccount> searchAccounts(String keyword, String enabledFilter, String bindingFilter, Pageable pageable) {
        return frontAccountRepository.searchAccounts(
                blankToNull(keyword),
                parseEnabledFilter(enabledFilter),
                parseBindingFilter(bindingFilter),
                pageable);
    }

    @Transactional
    public FrontAccount createAccount(String account, String rawPassword, String displayName, String phone, String email, String authorizedBankCodes) {
        return createAccount(account, rawPassword, displayName, phone, email, authorizedBankCodes, null, FrontPermissionPlan.BASIC.getCode());
    }

    @Transactional
    public FrontAccount createAccount(String account, String rawPassword, String displayName, String phone, String email, String authorizedBankCodes, LocalDateTime expiresAt) {
        return createAccount(account, rawPassword, displayName, phone, email, authorizedBankCodes, expiresAt, FrontPermissionPlan.BASIC.getCode());
    }

    @Transactional
    public FrontAccount createAccount(String account, String rawPassword, String displayName, String phone, String email, String authorizedBankCodes, LocalDateTime expiresAt, String permissionPlan) {
        String normalized = account == null ? "" : account.trim();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("登录账号不能为空");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于 6 位");
        }
        if (frontAccountRepository.existsByAccount(normalized)) {
            throw new IllegalArgumentException("登录账号已存在");
        }

        FrontAccount entity = new FrontAccount();
        entity.setAccount(normalized);
        entity.setPasswordHash(passwordService.hash(rawPassword));
        entity.setDisplayName(normalizeDisplayName(displayName, normalized));
        entity.setPhone(blankToNull(phone));
        entity.setEmail(blankToNull(email));
        entity.setAuthorizedBankCodes(normalizeBankCodes(authorizedBankCodes));
        entity.setPermissionPlan(FrontPermissionPlan.fromCode(permissionPlan));
        entity.setExpiresAt(expiresAt);
        entity.setEnabled(true);
        return frontAccountRepository.save(entity);
    }

    @Transactional
    public void updateAccount(Long id, String displayName, String phone, String email, String authorizedBankCodes, LocalDateTime expiresAt) {
        updateAccount(id, displayName, phone, email, authorizedBankCodes, expiresAt, null);
    }

    @Transactional
    public void updateAccount(Long id, String displayName, String phone, String email, String authorizedBankCodes, LocalDateTime expiresAt, String permissionPlan) {
        FrontAccount account = findAccountOrThrow(id);
        account.setDisplayName(normalizeDisplayName(displayName, account.getAccount()));
        account.setPhone(blankToNull(phone));
        account.setEmail(blankToNull(email));
        account.setAuthorizedBankCodes(normalizeBankCodes(authorizedBankCodes));
        account.setPermissionPlan(FrontPermissionPlan.fromCode(permissionPlan));
        account.setExpiresAt(expiresAt);
        frontAccountRepository.save(account);
    }

    @Transactional
    public boolean toggleEnabled(Long id) {
        FrontAccount account = findAccountOrThrow(id);
        boolean enabled = !Boolean.TRUE.equals(account.getEnabled());
        account.setEnabled(enabled);
        if (!enabled) {
            account.setActiveSessionId(null);
            account.setLastHeartbeatAt(null);
        }
        frontAccountRepository.save(account);
        return enabled;
    }

    @Transactional
    public void unbindMachine(Long id) {
        FrontAccount account = findAccountOrThrow(id);
        account.setBoundMachineCode(null);
        account.setBoundAt(null);
        account.setActiveSessionId(null);
        account.setLastHeartbeatAt(null);
        frontAccountRepository.save(account);
    }

    @Transactional
    public void resetPassword(Long id, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于 6 位");
        }
        FrontAccount account = findAccountOrThrow(id);
        account.setPasswordHash(passwordService.hash(rawPassword));
        account.setActiveSessionId(null);
        account.setLastHeartbeatAt(null);
        frontAccountRepository.save(account);
    }

    @Transactional
    public void deleteAccount(Long id) {
        frontAccountRepository.delete(findAccountOrThrow(id));
    }

    private FrontAccount findAccountOrThrow(Long id) {
        return frontAccountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("账号不存在或已被删除，请刷新列表"));
    }

    private static Boolean parseEnabledFilter(String enabledFilter) {
        if ("ENABLED".equalsIgnoreCase(enabledFilter)) {
            return true;
        }
        if ("DISABLED".equalsIgnoreCase(enabledFilter)) {
            return false;
        }
        return null;
    }

    private static Boolean parseBindingFilter(String bindingFilter) {
        if ("BOUND".equalsIgnoreCase(bindingFilter)) {
            return true;
        }
        if ("UNBOUND".equalsIgnoreCase(bindingFilter)) {
            return false;
        }
        return null;
    }

    private static String normalizeDisplayName(String displayName, String fallback) {
        String value = displayName == null ? "" : displayName.trim();
        return value.isBlank() ? fallback : value;
    }

    private String normalizeBankCodes(String authorizedBankCodes) {
        String value = authorizedBankCodes == null ? "" : authorizedBankCodes.trim();
        if (value.isBlank() || "*".equals(value)) {
            return "*";
        }

        Set<String> activeCodes = bankCatalogRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc()
                .stream()
                .map(item -> item.getCode().trim())
                .collect(Collectors.toSet());
        LinkedHashSet<String> requestedCodes = new LinkedHashSet<>();
        for (String item : value.split(",")) {
            String code = item.trim();
            if (!code.isBlank()) {
                requestedCodes.add(code);
            }
        }

        if (requestedCodes.isEmpty()) {
            return "*";
        }
        for (String code : requestedCodes) {
            if (!activeCodes.contains(code)) {
                throw new IllegalArgumentException("授权银行不存在或已停用：" + code);
            }
        }
        return String.join(",", requestedCodes);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }
}
