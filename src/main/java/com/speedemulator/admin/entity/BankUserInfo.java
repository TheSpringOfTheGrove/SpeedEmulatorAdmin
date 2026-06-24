package com.speedemulator.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "bank_user_infos", indexes = {
        @Index(name = "idx_bank_user_infos_bank_code", columnList = "bankCode"),
        @Index(name = "idx_bank_user_infos_account_no", columnList = "accountNo"),
        @Index(name = "idx_bank_user_infos_user_code", columnList = "userCode")
})
public class BankUserInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bankCatalogId;

    @Column(nullable = false, length = 64)
    private String bankCode;

    @Column(nullable = false, length = 64)
    private String bankName;

    @Column(nullable = false, length = 32)
    private String bankCategory;

    @Column(length = 96)
    private String userCode;

    @Column(nullable = false, length = 96)
    private String accountName;

    @Column(nullable = false, length = 128)
    private String accountNo;

    @Column(length = 32)
    private String idNumber;

    @Column(length = 32)
    private String phoneNumber;

    @Column(length = 128)
    private String openBranch;

    @Column(precision = 18, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(length = 128)
    private String loginPassword;

    @Column(length = 128)
    private String paymentPassword;

    @Column(length = 128)
    private String uShieldNo;

    @Column(length = 512)
    private String remark;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    @Column(length = 64)
    private String transactionType;

    @Column(length = 16)
    private String currency = "RMB";

    @Column(length = 64)
    private String chapterCode;

    @Column(length = 128)
    private String chapterBranch;

    @Column(nullable = false)
    private Boolean shouldPrintSeal = false;

    @Column(precision = 18, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean autoCalculateInterest = false;

    @Column(length = 512)
    private String sealImagePath;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
