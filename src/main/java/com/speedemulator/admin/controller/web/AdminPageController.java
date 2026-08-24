package com.speedemulator.admin.controller.web;

import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import com.speedemulator.admin.repository.LoginLogRepository;
import com.speedemulator.admin.service.AnnouncementConfigService;
import com.speedemulator.admin.service.BankUserInfoService;
import com.speedemulator.admin.service.FrontAccountService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
public class AdminPageController {
    private final FrontAccountService frontAccountService;
    private final FrontAccountRepository frontAccountRepository;
    private final BankCatalogRepository bankCatalogRepository;
    private final LoginLogRepository loginLogRepository;
    private final BankUserInfoService bankUserInfoService;
    private final AnnouncementConfigService announcementConfigService;

    public AdminPageController(
            FrontAccountService frontAccountService,
            FrontAccountRepository frontAccountRepository,
            BankCatalogRepository bankCatalogRepository,
            LoginLogRepository loginLogRepository,
            BankUserInfoService bankUserInfoService,
            AnnouncementConfigService announcementConfigService) {
        this.frontAccountService = frontAccountService;
        this.frontAccountRepository = frontAccountRepository;
        this.bankCatalogRepository = bankCatalogRepository;
        this.loginLogRepository = loginLogRepository;
        this.bankUserInfoService = bankUserInfoService;
        this.announcementConfigService = announcementConfigService;
    }

    @GetMapping("/admin/workspace")
    public String workspace(Model model, HttpSession session) {
        addCommon(model, session, "workspace");
        return "admin/workspace";
    }

    @GetMapping("/admin/home")
    public String home(Model model, HttpSession session) {
        addCommon(model, session, "home");
        model.addAttribute("frontAccountCount", frontAccountRepository.count());
        model.addAttribute("bankCount", bankCatalogRepository.count());
        model.addAttribute("recentLogs", loginLogRepository.findTop80ByOrderByCreatedAtDesc().stream().limit(8).toList());
        return "admin/home";
    }

    @GetMapping("/admin/accounts")
    public String accounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(required = false) String clientMessage,
            @RequestParam(required = false) String clientError,
            Model model,
            HttpSession session) {
        String enabledFilter = normalizeEnabledFilter(enabled);
        String bindingFilter = normalizeBindingFilter(binding);
        addCommon(model, session, "accounts");
        model.addAttribute("accounts", frontAccountService.searchAccounts(keyword, enabledFilter, bindingFilter));
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("enabledFilter", enabledFilter);
        model.addAttribute("bindingFilter", bindingFilter);
        if (clientMessage != null && !clientMessage.isBlank()) {
            model.addAttribute("message", clientMessage.trim());
        }
        if (clientError != null && !clientError.isBlank()) {
            model.addAttribute("error", clientError.trim());
        }
        return "admin/accounts";
    }

    @PostMapping("/admin/accounts")
    public String createAccount(
            @RequestParam String account,
            @RequestParam String password,
            @RequestParam(required = false) String displayName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "*") String authorizedBankCodes,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime expiresAt,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.createAccount(account, password, displayName, phone, email, authorizedBankCodes, expiresAt);
            redirectAttributes.addFlashAttribute("message", "前台登录账号创建成功，列表已刷新");
            return "redirect:/admin/accounts";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @PostMapping("/admin/accounts/{id}/edit")
    public String editAccount(
            @PathVariable Long id,
            @RequestParam(required = false) String displayName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "*") String authorizedBankCodes,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime expiresAt,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.updateAccount(id, displayName, phone, email, authorizedBankCodes, expiresAt);
            redirectAttributes.addFlashAttribute("message", "账号信息已保存，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @PostMapping("/admin/accounts/{id}/toggle")
    public String toggleAccount(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            boolean enabledNow = frontAccountService.toggleEnabled(id);
            redirectAttributes.addFlashAttribute("message", (enabledNow ? "账号已启用" : "账号已停用") + "，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @PostMapping("/admin/accounts/{id}/unbind")
    public String unbindAccountMachine(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.unbindMachine(id);
            redirectAttributes.addFlashAttribute("message", "机器绑定已解除，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @PostMapping("/admin/accounts/{id}/reset-password")
    public String resetAccountPassword(
            @PathVariable Long id,
            @RequestParam String newPassword,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.resetPassword(id, newPassword);
            redirectAttributes.addFlashAttribute("message", "密码已重置，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @PostMapping("/admin/accounts/{id}/delete")
    public String deleteAccount(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.deleteAccount(id);
            redirectAttributes.addFlashAttribute("message", "账号已删除，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding);
    }

    @GetMapping("/admin/banks")
    public String banks(@RequestParam(defaultValue = "个人") String category, Model model, HttpSession session) {
        addCommon(model, session, "banks");
        var banks = bankCatalogRepository.findByCategoryOrderBySortOrderAsc(category);
        model.addAttribute("category", category);
        model.addAttribute("banks", banks);
        model.addAttribute("selectedBank", banks.stream().findFirst().orElse(null));
        return "admin/banks";
    }

    @GetMapping("/admin/banks/{id}/users")
    public String bankUsers(@PathVariable Long id, Model model, HttpSession session) {
        addCommon(model, session, "banks");
        BankCatalog bank = bankCatalogRepository.findById(id).orElseThrow();
        model.addAttribute("bank", bank);
        model.addAttribute("users", bankUserInfoService.listByBankCatalogId(id));
        return "admin/bank-users";
    }

    @GetMapping("/admin/announcement")
    public String announcement(Model model, HttpSession session) {
        addCommon(model, session, "announcement");
        model.addAttribute("announcement", announcementConfigService.getOrCreate());
        return "admin/announcement";
    }

    @PostMapping("/admin/announcement")
    public String updateAnnouncement(
            @RequestParam String contactConfig,
            @RequestParam String announcementContent,
            RedirectAttributes redirectAttributes) {
        announcementConfigService.update(contactConfig, announcementContent);
        redirectAttributes.addFlashAttribute("message", "公告配置已保存");
        return "redirect:/admin/announcement";
    }

    @GetMapping("/admin/logs")
    public String logs(Model model, HttpSession session) {
        addCommon(model, session, "logs");
        model.addAttribute("logs", loginLogRepository.findTop80ByOrderByCreatedAtDesc());
        return "admin/logs";
    }

    private void addCommon(Model model, HttpSession session, String activeMenu) {
        model.addAttribute("adminName", session.getAttribute("ADMIN_DISPLAY_NAME"));
        model.addAttribute("activeMenu", activeMenu);
    }

    private static String redirectToAccounts(RedirectAttributes redirectAttributes, String keyword, String enabled, String binding) {
        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        if (!trimmedKeyword.isBlank()) {
            redirectAttributes.addAttribute("keyword", trimmedKeyword);
        }
        redirectAttributes.addAttribute("enabled", normalizeEnabledFilter(enabled));
        redirectAttributes.addAttribute("binding", normalizeBindingFilter(binding));
        return "redirect:/admin/accounts";
    }

    private static String normalizeEnabledFilter(String enabled) {
        if ("ENABLED".equalsIgnoreCase(enabled)) {
            return "ENABLED";
        }
        if ("DISABLED".equalsIgnoreCase(enabled)) {
            return "DISABLED";
        }
        return "ALL";
    }

    private static String normalizeBindingFilter(String binding) {
        if ("BOUND".equalsIgnoreCase(binding)) {
            return "BOUND";
        }
        if ("UNBOUND".equalsIgnoreCase(binding)) {
            return "UNBOUND";
        }
        return "ALL";
    }
}
