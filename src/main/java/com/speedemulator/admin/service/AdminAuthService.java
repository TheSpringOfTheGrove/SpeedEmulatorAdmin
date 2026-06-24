package com.speedemulator.admin.service;

import com.speedemulator.admin.entity.AdminUser;
import com.speedemulator.admin.repository.AdminUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AdminAuthService {
    public static final String SESSION_ADMIN_ID = "ADMIN_USER_ID";
    public static final String SESSION_ADMIN_NAME = "ADMIN_DISPLAY_NAME";

    private final AdminUserRepository adminUserRepository;
    private final PasswordService passwordService;
    private final LoginLogService loginLogService;

    public AdminAuthService(AdminUserRepository adminUserRepository, PasswordService passwordService, LoginLogService loginLogService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordService = passwordService;
        this.loginLogService = loginLogService;
    }

    @Transactional
    public Optional<AdminUser> login(String username, String password, HttpServletRequest request) {
        String normalized = username == null ? "" : username.trim();
        Optional<AdminUser> user = adminUserRepository.findByUsername(normalized);
        if (user.isEmpty() || !Boolean.TRUE.equals(user.get().getEnabled())) {
            loginLogService.record("ADMIN", normalized, false, "账号不存在或已停用", null, request);
            return Optional.empty();
        }

        AdminUser adminUser = user.get();
        if (!passwordService.matches(password, adminUser.getPasswordHash())) {
            loginLogService.record("ADMIN", normalized, false, "密码错误", null, request);
            return Optional.empty();
        }

        if (passwordService.needsMd5Migration(adminUser.getPasswordHash())) {
            adminUser.setPasswordHash(passwordService.hash(password));
            adminUserRepository.save(adminUser);
        }

        loginLogService.record("ADMIN", normalized, true, "后台登录成功", null, request);
        return Optional.of(adminUser);
    }
}
