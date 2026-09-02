package com.speedemulator.admin.entity;

public enum FrontPermissionPlan {
    BASIC("基础版本", true, false, false),
    ENHANCED("增强版", true, false, true),
    UNIVERSAL("通用版", true, true, true);

    private final String label;
    private final boolean canUsePersonalBank;
    private final boolean canUseCorporateBank;
    private final boolean canUploadPdf;

    FrontPermissionPlan(String label, boolean canUsePersonalBank, boolean canUseCorporateBank, boolean canUploadPdf) {
        this.label = label;
        this.canUsePersonalBank = canUsePersonalBank;
        this.canUseCorporateBank = canUseCorporateBank;
        this.canUploadPdf = canUploadPdf;
    }

    public String getCode() {
        return name();
    }

    public String getLabel() {
        return label;
    }

    public boolean isCanUsePersonalBank() {
        return canUsePersonalBank;
    }

    public boolean isCanUseCorporateBank() {
        return canUseCorporateBank;
    }

    public boolean isCanUploadPdf() {
        return canUploadPdf;
    }

    public boolean allowsBankCategory(String category) {
        if ("对公".equals(category)) {
            return canUseCorporateBank;
        }
        return true;
    }

    public static FrontPermissionPlan normalize(FrontPermissionPlan plan) {
        return plan == null ? BASIC : plan;
    }

    public static FrontPermissionPlan fromCode(String code) {
        if (code == null || code.isBlank()) {
            return BASIC;
        }
        for (FrontPermissionPlan plan : values()) {
            if (plan.name().equalsIgnoreCase(code.trim())) {
                return plan;
            }
        }
        throw new IllegalArgumentException("账号版本无效");
    }
}
