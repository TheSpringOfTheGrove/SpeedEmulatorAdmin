package com.speedemulator.admin.config;

import com.speedemulator.admin.service.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminLoginInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Object adminId = request.getSession().getAttribute(AdminAuthService.SESSION_ADMIN_ID);
        if (adminId != null) {
            return true;
        }

        response.sendRedirect("/login");
        return false;
    }
}
