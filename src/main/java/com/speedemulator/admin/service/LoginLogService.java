package com.speedemulator.admin.service;

import com.speedemulator.admin.entity.LoginLog;
import com.speedemulator.admin.repository.LoginLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginLogService {
    private final LoginLogRepository loginLogRepository;

    public LoginLogService(LoginLogRepository loginLogRepository) {
        this.loginLogRepository = loginLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String loginType, String account, boolean success, String message, String machineCode, HttpServletRequest request) {
        record(loginType, account, success, message, machineCode, request, null, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            String loginType,
            String account,
            boolean success,
            String message,
            String machineCode,
            HttpServletRequest request,
            String networkIp,
            String loginRegion) {
        LoginLog log = new LoginLog();
        log.setLoginType(loginType);
        log.setAccount(account == null ? "" : account);
        log.setSuccess(success);
        log.setMessage(message);
        log.setMachineCode(machineCode);
        log.setIpAddress(resolveIp(request, networkIp));
        log.setLoginRegion(limitLength(blankToNull(loginRegion), 128));
        loginLogRepository.save(log);
    }

    public String resolveIp(HttpServletRequest request) {
        return resolveIp(request, null);
    }

    public String resolveIp(HttpServletRequest request, String networkIp) {
        String normalizedNetworkIp = blankToNull(networkIp);
        if (normalizedNetworkIp != null) {
            return limitLength(normalizedNetworkIp, 64);
        }
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return limitLength(forwarded.split(",")[0].trim(), 64);
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return limitLength(realIp.trim(), 64);
        }
        return limitLength(request.getRemoteAddr(), 64);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private static String limitLength(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
