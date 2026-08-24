package com.speedemulator.admin.config;

import com.speedemulator.admin.entity.AdminUser;
import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.repository.AdminUserRepository;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import com.speedemulator.admin.service.FrontAccountService;
import com.speedemulator.admin.service.PasswordService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_DISPLAY_NAME = "系统管理员";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin@123~!";

    private final AdminUserRepository adminUserRepository;
    private final BankCatalogRepository bankCatalogRepository;
    private final FrontAccountRepository frontAccountRepository;
    private final FrontAccountService frontAccountService;
    private final PasswordService passwordService;

    public DataInitializer(
            AdminUserRepository adminUserRepository,
            BankCatalogRepository bankCatalogRepository,
            FrontAccountRepository frontAccountRepository,
            FrontAccountService frontAccountService,
            PasswordService passwordService) {
        this.adminUserRepository = adminUserRepository;
        this.bankCatalogRepository = bankCatalogRepository;
        this.frontAccountRepository = frontAccountRepository;
        this.frontAccountService = frontAccountService;
        this.passwordService = passwordService;
    }

    @Override
    public void run(String... args) {
        seedAdmin();
        seedBanks();
        seedDemoFrontAccount();
    }

    private void seedAdmin() {
        adminUserRepository.findByUsername(DEFAULT_ADMIN_USERNAME).map(user -> {
            boolean changed = false;
            if (!DEFAULT_ADMIN_DISPLAY_NAME.equals(user.getDisplayName())) {
                user.setDisplayName(DEFAULT_ADMIN_DISPLAY_NAME);
                changed = true;
            }
            if (!Boolean.TRUE.equals(user.getEnabled())) {
                user.setEnabled(true);
                changed = true;
            }
            if (!passwordService.matches(DEFAULT_ADMIN_PASSWORD, user.getPasswordHash())) {
                user.setPasswordHash(passwordService.hash(DEFAULT_ADMIN_PASSWORD));
                changed = true;
            }
            return changed ? adminUserRepository.save(user) : user;
        }).orElseGet(() -> {
            AdminUser user = new AdminUser();
            user.setUsername(DEFAULT_ADMIN_USERNAME);
            user.setDisplayName(DEFAULT_ADMIN_DISPLAY_NAME);
            user.setPasswordHash(passwordService.hash(DEFAULT_ADMIN_PASSWORD));
            user.setEnabled(true);
            return adminUserRepository.save(user);
        });
    }

    private void seedDemoFrontAccount() {
        if (frontAccountRepository.count() == 0 && !frontAccountRepository.existsByAccount("demo@qq.com")) {
            frontAccountService.createAccount("demo@qq.com", "Aa123456!", "演示前台账号", "", "demo@qq.com", "*");
        }
    }

    private void seedBanks() {
        Map<String, String[]> banks = new LinkedHashMap<>();
        banks.put("个人", new String[]{"支付宝", "微信", "广西北部湾", "成都农商银行", "成都银行", "桂林银行", "个人农商", "工行", "光大", "广发", "华夏", "建行", "交行", "民生", "农行", "平安", "浦发", "兴业", "邮政", "招行", "中信", "中行"});
        banks.put("对公", new String[]{"对公农商", "民生对公", "中信对公", "工行对公", "农行对公", "中行对公", "光大对公", "平安对公", "广发对公", "浦发对公", "华夏对公", "兴业对公", "建行对公", "邮政对公", "交行对公", "招行对公"});
        banks.put("地方", new String[]{"四川农商", "四川银行", "安徽农金", "东莞银行", "西安银行", "河南农商"});
        banks.put("凭条", new String[]{"银行凭条", "转账回单"});

        banks.forEach((category, names) -> {
            for (int i = 0; i < names.length; i++) {
                String code = buildCode(category, names[i]);
                int sort = i + 1;
                bankCatalogRepository.findByCode(code).orElseGet(() -> {
                    BankCatalog bank = new BankCatalog();
                    bank.setCode(code);
                    bank.setName(names[sort - 1]);
                    bank.setCategory(category);
                    bank.setEnabled(true);
                    bank.setSortOrder(sort);
                    return bankCatalogRepository.save(bank);
                });
            }
        });
    }

    private static String buildCode(String category, String name) {
        String prefix = switch (category) {
            case "个人" -> "P";
            case "对公" -> "C";
            case "地方" -> "L";
            default -> "R";
        };
        return prefix + "_" + Integer.toHexString(name.hashCode()).toUpperCase();
    }
}
