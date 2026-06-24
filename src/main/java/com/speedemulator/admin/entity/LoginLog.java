package com.speedemulator.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "login_logs", indexes = {
        @Index(name = "idx_login_logs_account", columnList = "account"),
        @Index(name = "idx_login_logs_created_at", columnList = "createdAt")
})
public class LoginLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String loginType;

    @Column(nullable = false, length = 96)
    private String account;

    @Column(nullable = false)
    private Boolean success;

    @Column(nullable = false, length = 255)
    private String message;

    @Column(length = 128)
    private String machineCode;

    @Column(length = 64)
    private String ipAddress;

    @Column(length = 128)
    private String loginRegion;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
