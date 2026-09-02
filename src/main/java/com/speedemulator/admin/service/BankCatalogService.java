package com.speedemulator.admin.service;

import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.BankUserInfoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class BankCatalogService {
    public static final Set<String> CATEGORIES = Set.of("个人", "对公", "地方", "凭条");

    private final BankCatalogRepository bankCatalogRepository;
    private final BankUserInfoRepository bankUserInfoRepository;

    public BankCatalogService(BankCatalogRepository bankCatalogRepository, BankUserInfoRepository bankUserInfoRepository) {
        this.bankCatalogRepository = bankCatalogRepository;
        this.bankUserInfoRepository = bankUserInfoRepository;
    }

    @Transactional
    public BankCatalog create(String name, String code, String category, Integer sortOrder, boolean enabled) {
        String normalizedName = normalizeRequired(name, "银行名称不能为空");
        String normalizedCategory = normalizeCategory(category);
        String normalizedCode = normalize(code);
        boolean autoCode = normalizedCode == null;
        if (autoCode) {
            normalizedCode = nextGeneratedCode(normalizedCategory, normalizedName);
        } else if (bankCatalogRepository.existsByCode(normalizedCode)) {
            throw new IllegalArgumentException("银行 Code 已存在");
        }

        BankCatalog bank = new BankCatalog();
        bank.setName(normalizedName);
        bank.setCode(normalizedCode);
        bank.setCategory(normalizedCategory);
        bank.setSortOrder(normalizeSortOrder(sortOrder));
        bank.setEnabled(enabled);
        return bankCatalogRepository.save(bank);
    }

    @Transactional
    public void update(Long id, String name, String category, Integer sortOrder, boolean enabled) {
        BankCatalog bank = findBankOrThrow(id);
        bank.setName(normalizeRequired(name, "银行名称不能为空"));
        bank.setCategory(normalizeCategory(category));
        bank.setSortOrder(normalizeSortOrder(sortOrder));
        bank.setEnabled(enabled);
        bankCatalogRepository.save(bank);
        bankUserInfoRepository.updateBankSnapshot(bank.getId(), bank.getName(), bank.getCategory());
    }

    @Transactional
    public boolean toggleEnabled(Long id) {
        BankCatalog bank = findBankOrThrow(id);
        boolean enabled = !Boolean.TRUE.equals(bank.getEnabled());
        bank.setEnabled(enabled);
        bankCatalogRepository.save(bank);
        return enabled;
    }

    @Transactional
    public void delete(Long id) {
        BankCatalog bank = findBankOrThrow(id);
        long userCount = bankUserInfoRepository.countByBankCatalogId(id);
        if (userCount > 0) {
            throw new IllegalArgumentException("该银行下已有用户数据，请先停用或处理用户数据后再删除");
        }
        bankCatalogRepository.delete(bank);
    }

    private BankCatalog findBankOrThrow(Long id) {
        return bankCatalogRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("银行不存在或已被删除，请刷新列表"));
    }

    private String nextGeneratedCode(String category, String name) {
        String base = buildCode(category, name);
        String candidate = base;
        int suffix = 2;
        while (bankCatalogRepository.existsByCode(candidate)) {
            String ending = "_" + suffix;
            int maxBaseLength = Math.max(1, 64 - ending.length());
            candidate = base.substring(0, Math.min(base.length(), maxBaseLength)) + ending;
            suffix++;
        }
        return candidate;
    }

    private static String buildCode(String category, String name) {
        String prefix = switch (category) {
            case "个人" -> "P";
            case "对公" -> "C";
            case "地方" -> "L";
            default -> "R";
        };
        return prefix + "_" + Integer.toHexString(name.hashCode()).toUpperCase();
    }

    private static String normalizeCategory(String category) {
        String normalized = normalizeRequired(category, "银行分类不能为空");
        if (!CATEGORIES.contains(normalized)) {
            throw new IllegalArgumentException("银行分类无效");
        }
        return normalized;
    }

    private static Integer normalizeSortOrder(Integer sortOrder) {
        return sortOrder == null ? 0 : Math.max(0, sortOrder);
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
}
