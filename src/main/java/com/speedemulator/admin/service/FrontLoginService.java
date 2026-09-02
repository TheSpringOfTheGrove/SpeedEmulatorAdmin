package com.speedemulator.admin.service;

import com.speedemulator.admin.dto.BankInfoDto;
import com.speedemulator.admin.dto.FrontLoginRequest;
import com.speedemulator.admin.dto.FrontLoginResponse;
import com.speedemulator.admin.dto.FrontOnlineStatusResponse;
import com.speedemulator.admin.dto.JwtClaims;
import com.speedemulator.admin.entity.BankCatalog;
import com.speedemulator.admin.entity.FrontAccount;
import com.speedemulator.admin.entity.FrontPermissionPlan;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FrontLoginService {
    private final FrontAccountRepository frontAccountRepository;
    private final BankCatalogRepository bankCatalogRepository;
    private final PasswordService passwordService;
    private final LoginLogService loginLogService;
    private final JwtService jwtService;
    private final long apiTokenHours;

    public FrontLoginService(
            FrontAccountRepository frontAccountRepository,
            BankCatalogRepository bankCatalogRepository,
            PasswordService passwordService,
            LoginLogService loginLogService,
            JwtService jwtService,
            @Value("${speed-emulator.api-token-hours:12}") long apiTokenHours) {
        this.frontAccountRepository = frontAccountRepository;
        this.bankCatalogRepository = bankCatalogRepository;
        this.passwordService = passwordService;
        this.loginLogService = loginLogService;
        this.jwtService = jwtService;
        this.apiTokenHours = apiTokenHours;
    }

    @Transactional
    public FrontLoginResponse login(FrontLoginRequest request, HttpServletRequest servletRequest) {
        String accountName = normalize(request.getAccount());
        String machineCode = normalize(request.getMachineCode());
        if (machineCode.isBlank()) {
            recordFrontLogin(request, accountName, false, "机器码不能为空", null, servletRequest);
            throw new IllegalArgumentException("机器码不能为空");
        }

        FrontAccount account = frontAccountRepository.findByAccount(accountName)
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .orElseThrow(() -> {
                    recordFrontLogin(request, accountName, false, "账号不存在或已停用", machineCode, servletRequest);
                    return new IllegalArgumentException("账号不存在或已停用");
                });

        if (account.isExpired()) {
            recordFrontLogin(request, accountName, false, "账号已过期", machineCode, servletRequest);
            throw new IllegalArgumentException("账号已过期，请联系系统管理员");
        }

        if (!passwordService.matches(request.getPassword(), account.getPasswordHash())) {
            recordFrontLogin(request, accountName, false, "密码错误", machineCode, servletRequest);
            throw new IllegalArgumentException("账号或密码错误");
        }

        if (passwordService.needsMd5Migration(account.getPasswordHash())) {
            account.setPasswordHash(passwordService.hash(request.getPassword()));
        }

        LocalDateTime loginAt = LocalDateTime.now();
        if (account.getBoundMachineCode() == null || account.getBoundMachineCode().isBlank()) {
            account.setBoundMachineCode(machineCode);
            account.setBoundAt(loginAt);
        } else if (!account.getBoundMachineCode().equals(machineCode)) {
            recordFrontLogin(request, accountName, false, "账号已绑定其他机器", machineCode, servletRequest);
            throw new IllegalArgumentException("账号已绑定其他机器，请联系后台管理员解除绑定");
        }

        account.setLastLoginAt(loginAt);
        account.setLastLoginIp(loginLogService.resolveIp(servletRequest, request.getNetworkIp()));
        account.setLastMachineCode(machineCode);
        account.setLastHeartbeatAt(loginAt);
        frontAccountRepository.save(account);
        List<BankInfoDto> banks = resolveAuthorizedBanks(account);
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(apiTokenHours);
        String token = jwtService.generate(account, machineCode, expiresAt);
        recordFrontLogin(request, accountName, true, "前台登录成功", machineCode, servletRequest);
        return buildResponse(token, expiresAt, account, machineCode, banks);
    }

    @Transactional
    public FrontLoginResponse validateToken(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        JwtClaims claims = jwtService.verify(token);
        FrontAccount account = frontAccountRepository.findById(claims.accountId())
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .orElseThrow(() -> new IllegalArgumentException("账号不存在或已停用"));

        ensureTokenAccountUsable(account, claims.machineCode());
        account.setLastHeartbeatAt(LocalDateTime.now());
        account.setLastMachineCode(claims.machineCode());
        frontAccountRepository.save(account);

        return buildResponse(token, claims.expiresAt(), account, claims.machineCode(), resolveAuthorizedBanks(account));
    }

    @Transactional
    public FrontOnlineStatusResponse heartbeat(String authorizationHeader) {
        JwtClaims claims = jwtService.verify(extractBearerToken(authorizationHeader));
        FrontAccount account = frontAccountRepository.findById(claims.accountId())
                .filter(item -> Boolean.TRUE.equals(item.getEnabled()))
                .orElseThrow(() -> new IllegalArgumentException("账号不存在或已停用"));

        ensureTokenAccountUsable(account, claims.machineCode());

        LocalDateTime heartbeatAt = LocalDateTime.now();
        account.setLastHeartbeatAt(heartbeatAt);
        account.setLastMachineCode(claims.machineCode());
        frontAccountRepository.save(account);

        return new FrontOnlineStatusResponse(
                account.getId(),
                account.getAccount(),
                account.isOnline(),
                account.getLastHeartbeatAt(),
                account.getExpiresAt(),
                FrontAccount.ONLINE_TIMEOUT_MINUTES * 60);
    }

    private FrontLoginResponse buildResponse(String token, LocalDateTime expiresAt, FrontAccount account, String machineCode, List<BankInfoDto> banks) {
        FrontPermissionPlan plan = account.getEffectivePermissionPlan();
        return new FrontLoginResponse(
                token,
                "Bearer",
                expiresAt,
                account.getId(),
                account.getAccount(),
                account.getDisplayName(),
                machineCode,
                plan.getCode(),
                plan.getLabel(),
                plan.isCanUsePersonalBank(),
                plan.isCanUseCorporateBank(),
                plan.isCanUploadPdf(),
                banks);
    }

    private List<BankInfoDto> resolveAuthorizedBanks(FrontAccount account) {
        FrontPermissionPlan plan = account.getEffectivePermissionPlan();
        String codes = account.getAuthorizedBankCodes();
        if (codes == null || codes.isBlank() || "*".equals(codes.trim())) {
            return bankCatalogRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc()
                    .stream()
                    .filter(bank -> plan.allowsBankCategory(bank.getCategory()))
                    .map(this::toDto)
                    .toList();
        }

        List<String> allowed = Arrays.stream(codes.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .collect(Collectors.toList());

        return bankCatalogRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc()
                .stream()
                .filter(bank -> allowed.contains(bank.getCode()))
                .filter(bank -> plan.allowsBankCategory(bank.getCategory()))
                .map(this::toDto)
                .toList();
    }

    private BankInfoDto toDto(BankCatalog bank) {
        return new BankInfoDto(bank.getCode(), bank.getName(), bank.getCategory());
    }

    private static void ensureTokenAccountUsable(FrontAccount account, String machineCode) {
        if (account.isExpired()) {
            throw new IllegalArgumentException("账号已过期，请联系系统管理员");
        }
        if (account.getBoundMachineCode() == null || !account.getBoundMachineCode().equals(machineCode)) {
            throw new IllegalArgumentException("账号机器绑定已变更，请重新登录");
        }
    }

    private void recordFrontLogin(
            FrontLoginRequest request,
            String accountName,
            boolean success,
            String message,
            String machineCode,
            HttpServletRequest servletRequest) {
        loginLogService.record(
                "FRONT",
                accountName,
                success,
                message,
                machineCode,
                servletRequest,
                request.getNetworkIp(),
                request.getLoginRegion());
    }

    private static String extractBearerToken(String authorizationHeader) {
        String value = normalize(authorizationHeader);
        if (!value.startsWith("Bearer ")) {
            throw new IllegalArgumentException("缺少 Bearer Token");
        }
        return value.substring("Bearer ".length()).trim();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
