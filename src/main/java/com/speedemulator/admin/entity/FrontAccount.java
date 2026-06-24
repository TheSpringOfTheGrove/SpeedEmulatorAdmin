package com.speedemulator.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "front_accounts", indexes = {
        @Index(name = "idx_front_accounts_account", columnList = "account", unique = true)
})
public class FrontAccount {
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

    @Column(length = 128)
    private String boundMachineCode;

    private LocalDateTime boundAt;

    private LocalDateTime lastLoginAt;

    @Column(length = 64)
    private String lastLoginIp;

    @Column(length = 128)
    private String lastMachineCode;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
