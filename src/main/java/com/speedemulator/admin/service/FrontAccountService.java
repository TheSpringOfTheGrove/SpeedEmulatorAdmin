package com.speedemulator.admin.service;

import com.speedemulator.admin.entity.FrontAccount;
import com.speedemulator.admin.repository.FrontAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FrontAccountService {
    private final FrontAccountRepository frontAccountRepository;
    private final PasswordService passwordService;

    public FrontAccountService(FrontAccountRepository frontAccountRepository, PasswordService passwordService) {
        this.frontAccountRepository = frontAccountRepository;
        this.passwordService = passwordService;
    }

    public List<FrontAccount> listAccounts() {
        return searchAccounts(null, "ALL", "ALL");
    }

    public List<FrontAccount> searchAccounts(String keyword, String enabledFilter, String bindingFilter) {
        return frontAccountRepository.searchAccounts(
                blankToNull(keyword),
                parseEnabledFilter(enabledFilter),
                parseBindingFilter(bindingFilter));
    }

    @Transactional
    public FrontAccount createAccount(String account, String rawPassword, String displayName, String phone, String email, String authorizedBankCodes) {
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
        entity.setEnabled(true);
        return frontAccountRepository.save(entity);
    }

    @Transactional
    public void updateAccount(Long id, String displayName, String phone, String email, String authorizedBankCodes) {
        FrontAccount account = frontAccountRepository.findById(id).orElseThrow();
        account.setDisplayName(normalizeDisplayName(displayName, account.getAccount()));
        account.setPhone(blankToNull(phone));
        account.setEmail(blankToNull(email));
        account.setAuthorizedBankCodes(normalizeBankCodes(authorizedBankCodes));
        frontAccountRepository.save(account);
    }

    @Transactional
    public void toggleEnabled(Long id) {
        FrontAccount account = frontAccountRepository.findById(id).orElseThrow();
        account.setEnabled(!Boolean.TRUE.equals(account.getEnabled()));
        frontAccountRepository.save(account);
    }

    @Transactional
    public void unbindMachine(Long id) {
        FrontAccount account = frontAccountRepository.findById(id).orElseThrow();
        account.setBoundMachineCode(null);
        account.setBoundAt(null);
        frontAccountRepository.save(account);
    }

    @Transactional
    public void resetPassword(Long id, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于 6 位");
        }
        FrontAccount account = frontAccountRepository.findById(id).orElseThrow();
        account.setPasswordHash(passwordService.hash(rawPassword));
        frontAccountRepository.save(account);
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

    private static String normalizeBankCodes(String authorizedBankCodes) {
        String value = authorizedBankCodes == null ? "" : authorizedBankCodes.trim();
        return value.isBlank() ? "*" : value;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }
}
