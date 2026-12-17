package com.speedemulator.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "front_accounts", indexes = {
        @Index(name = "idx_front_accounts_account", columnList = "account", unique = true),
        @Index(name = "idx_front_accounts_last_heartbeat_at", columnList = "last_heartbeat_at"),
        @Index(name = "idx_front_accounts_expires_at", columnList = "expires_at")
})
public class FrontAccount {
    public static final long ONLINE_TIMEOUT_MINUTES = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 96)
    private String account;

    @Column(nullable = false, length = 128)
    private String passwordHash;

    @Column(nullable = false, length = 64)
    private String displayName;

    @Column(length = 32)
    private String phone;

    @Column(length = 96)
    private String email;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(nullable = false, length = 1024)
    private String authorizedBankCodes = "";

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private FrontPermissionPlan permissionPlan = FrontPermissionPlan.BASIC;

    @Column(length = 128)
    private String boundMachineCode;

    private LocalDateTime boundAt;

    @Column(name = "active_session_id", length = 64)
    private String activeSessionId;

    private LocalDateTime lastLoginAt;

    @Column(length = 64)
    private String lastLoginIp;

    @Column(length = 128)
    private String lastMachineCode;

    @Column(name = "last_heartbeat_at")
    private LocalDateTime lastHeartbeatAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (permissionPlan == null) {
            permissionPlan = FrontPermissionPlan.BASIC;
        }
    }

    @Transient
    public FrontPermissionPlan getEffectivePermissionPlan() {
        return FrontPermissionPlan.normalize(permissionPlan);
    }

    @Transient
    public String getPermissionPlanCode() {
        return getEffectivePermissionPlan().getCode();
    }

    @Transient
    public String getPermissionPlanLabel() {
        return getEffectivePermissionPlan().getLabel();
    }

    @Transient
    public boolean isAllBanksAuthorized() {
        return authorizedBankCodes == null || authorizedBankCodes.isBlank() || "*".equals(authorizedBankCodes.trim());
    }

    @Transient
    public int getAuthorizedBankCount() {
        if (isAllBanksAuthorized()) {
            return 0;
        }
        int count = 0;
        for (String code : authorizedBankCodes.split(",")) {
            if (!code.trim().isBlank()) {
                count++;
            }
        }
        return count;
    }

    @Transient
    public String getAuthorizedBankSummary() {
        if (isAllBanksAuthorized()) {
            return "全部银行";
        }
        return "已选 " + getAuthorizedBankCount() + " 个银行";
    }

    @Transient
    public boolean isOnline() {
        return Boolean.TRUE.equals(enabled)
                && !isExpired()
                && activeSessionId != null
                && !activeSessionId.isBlank()
                && lastHeartbeatAt != null
                && !lastHeartbeatAt.isBefore(LocalDateTime.now().minusMinutes(ONLINE_TIMEOUT_MINUTES));
    }

    @Transient
    public boolean isExpired() {
        return expiresAt != null && !expiresAt.isAfter(LocalDateTime.now());
    }
}
