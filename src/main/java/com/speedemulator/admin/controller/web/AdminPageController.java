package com.speedemulator.admin.controller.web;

import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.entity.FrontPermissionPlan;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import com.speedemulator.admin.repository.LoginLogRepository;
import com.speedemulator.admin.service.AnnouncementConfigService;
import com.speedemulator.admin.service.BankCatalogService;
import com.speedemulator.admin.service.BankUserInfoService;
import com.speedemulator.admin.service.FrontAccountService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
public class AdminPageController {
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final FrontAccountService frontAccountService;
    private final FrontAccountRepository frontAccountRepository;
    private final BankCatalogRepository bankCatalogRepository;
    private final LoginLogRepository loginLogRepository;
    private final BankUserInfoService bankUserInfoService;
    private final BankCatalogService bankCatalogService;
    private final AnnouncementConfigService announcementConfigService;

    public AdminPageController(
            FrontAccountService frontAccountService,
            FrontAccountRepository frontAccountRepository,
            BankCatalogRepository bankCatalogRepository,
            LoginLogRepository loginLogRepository,
            BankUserInfoService bankUserInfoService,
            BankCatalogService bankCatalogService,
            AnnouncementConfigService announcementConfigService) {
        this.frontAccountService = frontAccountService;
        this.frontAccountRepository = frontAccountRepository;
        this.bankCatalogRepository = bankCatalogRepository;
        this.loginLogRepository = loginLogRepository;
        this.bankUserInfoService = bankUserInfoService;
        this.bankCatalogService = bankCatalogService;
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
        model.addAttribute("basicAccountCount", frontAccountRepository.countByPermissionPlanOrPermissionPlanIsNull(FrontPermissionPlan.BASIC));
        model.addAttribute("enhancedAccountCount", frontAccountRepository.countByPermissionPlan(FrontPermissionPlan.ENHANCED));
        model.addAttribute("universalAccountCount", frontAccountRepository.countByPermissionPlan(FrontPermissionPlan.UNIVERSAL));
        model.addAttribute("expiredAccountCount", frontAccountRepository.countByExpiresAtLessThanEqual(LocalDateTime.now()));
        model.addAttribute("disabledAccountCount", frontAccountRepository.countByEnabledFalse());

        Map<String, Long> enabledBankCounts = bankCatalogRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc()
                .stream()
                .collect(Collectors.groupingBy(BankCatalog::getCategory, Collectors.counting()));
        model.addAttribute("personalBankCount", enabledBankCounts.getOrDefault("个人", 0L));
        model.addAttribute("corporateBankCount", enabledBankCounts.getOrDefault("对公", 0L));
        model.addAttribute("localBankCount", enabledBankCounts.getOrDefault("地方", 0L));
        model.addAttribute("receiptBankCount", enabledBankCounts.getOrDefault("凭条", 0L));
        model.addAttribute("recentLogs", loginLogRepository.findTop80ByOrderByCreatedAtDesc().stream().limit(8).toList());
        return "admin/home";
    }

    @GetMapping("/admin/accounts")
    public String accounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String clientMessage,
            @RequestParam(required = false) String clientError,
            Model model,
            HttpSession session) {
        String enabledFilter = normalizeEnabledFilter(enabled);
        String bindingFilter = normalizeBindingFilter(binding);
        addCommon(model, session, "accounts");
        Page<?> accountsPage = frontAccountService.searchAccounts(keyword, enabledFilter, bindingFilter, pageRequest(page));
        model.addAttribute("accountsPage", accountsPage);
        model.addAttribute("accounts", accountsPage.getContent());
        addPagination(model, "account", accountsPage);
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
            @RequestParam(defaultValue = "BASIC") String permissionPlan,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.createAccount(account, password, displayName, phone, email, authorizedBankCodes, expiresAt, permissionPlan);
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
            @RequestParam(defaultValue = "BASIC") String permissionPlan,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.updateAccount(id, displayName, phone, email, authorizedBankCodes, expiresAt, permissionPlan);
            redirectAttributes.addFlashAttribute("message", "账号信息已保存，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, page);
    }

    @PostMapping("/admin/accounts/{id}/toggle")
    public String toggleAccount(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            boolean enabledNow = frontAccountService.toggleEnabled(id);
            redirectAttributes.addFlashAttribute("message", (enabledNow ? "账号已启用" : "账号已停用") + "，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, page);
    }

    @PostMapping({"/admin/accounts/{id}/offline", "/admin/accounts/{id}/unbind"})
    public String unbindAccountMachine(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.unbindMachine(id);
            redirectAttributes.addFlashAttribute("message", "当前登录会话已下线，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, page);
    }

    @PostMapping("/admin/accounts/{id}/reset-password")
    public String resetAccountPassword(
            @PathVariable Long id,
            @RequestParam String newPassword,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.resetPassword(id, newPassword);
            redirectAttributes.addFlashAttribute("message", "密码已重置，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, page);
    }

    @PostMapping("/admin/accounts/{id}/delete")
    public String deleteAccount(
            @PathVariable Long id,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ALL") String enabled,
            @RequestParam(defaultValue = "ALL") String binding,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            frontAccountService.deleteAccount(id);
            redirectAttributes.addFlashAttribute("message", "账号已删除，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, page);
    }

    @GetMapping("/admin/banks")
    public String banks(
            @RequestParam(defaultValue = "个人") String category,
            @RequestParam(defaultValue = "1") int page,
            Model model,
            HttpSession session) {
        addCommon(model, session, "banks");
        Page<BankCatalog> banksPage = bankCatalogRepository.findByCategoryOrderByEnabledDescSortOrderAscIdAsc(category, pageRequest(page));
        var banks = banksPage.getContent();
        model.addAttribute("category", category);
        model.addAttribute("banksPage", banksPage);
        model.addAttribute("banks", banks);
        addPagination(model, "bank", banksPage);
        model.addAttribute("selectedBank", banks.stream().findFirst().orElse(null));
        return "admin/banks";
    }

    @PostMapping("/admin/banks")
    public String createBank(
            @RequestParam String name,
            @RequestParam(required = false) String code,
            @RequestParam(defaultValue = "个人") String category,
            @RequestParam(required = false) Integer sortOrder,
            @RequestParam(defaultValue = "true") boolean enabled,
            RedirectAttributes redirectAttributes) {
        try {
            BankCatalog bank = bankCatalogService.create(name, code, category, sortOrder, enabled);
            redirectAttributes.addFlashAttribute("message", "银行已新增：" + bank.getName());
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToBanks(redirectAttributes, category, 1);
    }

    @PostMapping("/admin/banks/{id}/edit")
    public String editBank(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam(defaultValue = "个人") String category,
            @RequestParam(required = false) Integer sortOrder,
            @RequestParam(defaultValue = "true") boolean enabled,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            bankCatalogService.update(id, name, category, sortOrder, enabled);
            redirectAttributes.addFlashAttribute("message", "银行信息已保存，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToBanks(redirectAttributes, category, page);
    }

    @PostMapping("/admin/banks/{id}/toggle")
    public String toggleBank(
            @PathVariable Long id,
            @RequestParam(defaultValue = "个人") String category,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            boolean enabledNow = bankCatalogService.toggleEnabled(id);
            redirectAttributes.addFlashAttribute("message", enabledNow ? "银行已启用，授权下拉可选择" : "银行已停用，前台登录不会返回");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToBanks(redirectAttributes, category, page);
    }

    @PostMapping("/admin/banks/{id}/delete")
    public String deleteBank(
            @PathVariable Long id,
            @RequestParam(defaultValue = "个人") String category,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        try {
            bankCatalogService.delete(id);
            redirectAttributes.addFlashAttribute("message", "银行已删除，列表已刷新");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return redirectToBanks(redirectAttributes, category, page);
    }

    @GetMapping("/admin/banks/{id}/users")
    public String bankUsers(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            Model model,
            HttpSession session) {
        addCommon(model, session, "banks");
        BankCatalog bank = bankCatalogRepository.findById(id).orElseThrow();
        Page<?> usersPage = bankUserInfoService.pageByBankCatalogId(id, pageRequest(page));
        model.addAttribute("bank", bank);
        model.addAttribute("usersPage", usersPage);
        model.addAttribute("users", usersPage.getContent());
        addPagination(model, "user", usersPage);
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
    public String logs(
            @RequestParam(defaultValue = "1") int page,
            Model model,
            HttpSession session) {
        addCommon(model, session, "logs");
        Page<?> logsPage = loginLogRepository.findAllByOrderByCreatedAtDesc(pageRequest(page));
        model.addAttribute("logsPage", logsPage);
        model.addAttribute("logs", logsPage.getContent());
        addPagination(model, "log", logsPage);
        return "admin/logs";
    }

    private void addCommon(Model model, HttpSession session, String activeMenu) {
        model.addAttribute("adminName", session.getAttribute("ADMIN_DISPLAY_NAME"));
        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("permissionPlans", FrontPermissionPlan.values());
        model.addAttribute("bankOptions", bankCatalogRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc());
    }

    private static String redirectToAccounts(RedirectAttributes redirectAttributes, String keyword, String enabled, String binding) {
        return redirectToAccounts(redirectAttributes, keyword, enabled, binding, 1);
    }

    private static String redirectToAccounts(RedirectAttributes redirectAttributes, String keyword, String enabled, String binding, int page) {
        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        if (!trimmedKeyword.isBlank()) {
            redirectAttributes.addAttribute("keyword", trimmedKeyword);
        }
        redirectAttributes.addAttribute("enabled", normalizeEnabledFilter(enabled));
        redirectAttributes.addAttribute("binding", normalizeBindingFilter(binding));
        int normalizedPage = normalizePage(page);
        if (normalizedPage > 1) {
            redirectAttributes.addAttribute("page", normalizedPage);
        }
        return "redirect:/admin/accounts";
    }

    private static String redirectToBanks(RedirectAttributes redirectAttributes, String category, int page) {
        redirectAttributes.addAttribute("category", category == null || category.isBlank() ? "个人" : category.trim());
        int normalizedPage = normalizePage(page);
        if (normalizedPage > 1) {
            redirectAttributes.addAttribute("page", normalizedPage);
        }
        return "redirect:/admin/banks";
    }

    private static PageRequest pageRequest(int page) {
        return PageRequest.of(normalizePage(page) - 1, DEFAULT_PAGE_SIZE);
    }

    private static int normalizePage(int page) {
        return Math.max(1, page);
    }

    private static void addPagination(Model model, String prefix, Page<?> page) {
        int currentPage = page.getNumber() + 1;
        int totalPages = Math.max(page.getTotalPages(), 1);
        int startPage = Math.max(1, currentPage - 2);
        int endPage = Math.min(totalPages, startPage + 4);
        startPage = Math.max(1, endPage - 4);

        long from = page.isEmpty() ? 0 : (long) page.getNumber() * page.getSize() + 1;
        long to = page.isEmpty() ? 0 : from + page.getNumberOfElements() - 1;

        model.addAttribute(prefix + "PageNumber", currentPage);
        model.addAttribute(prefix + "PreviousPage", Math.max(1, currentPage - 1));
        model.addAttribute(prefix + "NextPage", Math.min(totalPages, currentPage + 1));
        model.addAttribute(prefix + "PageNumbers", IntStream.rangeClosed(startPage, endPage).boxed().toList());
        model.addAttribute(prefix + "PageFrom", from);
        model.addAttribute(prefix + "PageTo", to);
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
