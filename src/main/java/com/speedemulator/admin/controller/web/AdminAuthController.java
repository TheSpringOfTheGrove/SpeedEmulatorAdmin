package com.speedemulator.admin.controller.web;

import com.speedemulator.admin.entity.AdminUser;
import com.speedemulator.admin.service.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
public class AdminAuthController {
    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/admin/workspace";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String username,
            @RequestParam String password,
            HttpServletRequest request,
            Model model) {
        Optional<AdminUser> user = adminAuthService.login(username, password, request);
        if (user.isEmpty()) {
            model.addAttribute("error", "账号或密码错误");
            model.addAttribute("username", username);
            return "login";
        }

        HttpSession session = request.getSession(true);
        session.setAttribute(AdminAuthService.SESSION_ADMIN_ID, user.get().getId());
        session.setAttribute(AdminAuthService.SESSION_ADMIN_NAME, user.get().getDisplayName());
        return "redirect:/admin/workspace";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/login";
    }
}
