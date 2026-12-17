package com.speedemulator.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.speedemulator.admin.dto.FrontLoginRequest;
import com.speedemulator.admin.dto.FrontLoginResponse;
import com.speedemulator.admin.entity.FrontAccount;
import com.speedemulator.admin.entity.FrontPermissionPlan;
import com.speedemulator.admin.repository.BankCatalogRepository;
import com.speedemulator.admin.repository.FrontAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FrontLoginServiceTest {
    @Test
    void laterLoginInvalidatesPreviousSessionWithoutMachineBinding() {
        FrontAccountRepository accountRepository = mock(FrontAccountRepository.class);
        BankCatalogRepository bankRepository = mock(BankCatalogRepository.class);
        LoginLogService loginLogService = mock(LoginLogService.class);
        HttpServletRequest servletRequest = mock(HttpServletRequest.class);
        PasswordService passwordService = new PasswordService();
        JwtService jwtService = new JwtService(new ObjectMapper(), "single-session-test-secret");
        FrontLoginService service = new FrontLoginService(
                accountRepository,
                bankRepository,
                passwordService,
                loginLogService,
                jwtService,
                12);

        FrontAccount account = new FrontAccount();
        account.setId(7L);
        account.setAccount("user@example.com");
        account.setDisplayName("测试用户");
        account.setPasswordHash(passwordService.hash("Aa123456!"));
        account.setEnabled(true);
        account.setAuthorizedBankCodes("*");
        account.setPermissionPlan(FrontPermissionPlan.BASIC);

        when(accountRepository.findByAccount(account.getAccount())).thenReturn(Optional.of(account));
        when(accountRepository.findById(account.getId())).thenReturn(Optional.of(account));
        when(accountRepository.save(any(FrontAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(bankRepository.findByEnabledTrueOrderByCategoryAscSortOrderAsc()).thenReturn(List.of());
        when(loginLogService.resolveIp(any(HttpServletRequest.class), anyString())).thenReturn("127.0.0.1");

        FrontLoginResponse firstLogin = service.login(loginRequest("MACHINE-A"), servletRequest);
        String firstSessionId = account.getActiveSessionId();

        FrontLoginResponse secondLogin = service.login(loginRequest("MACHINE-B"), servletRequest);

        assertThat(firstLogin.machineCode()).isEqualTo("MACHINE-A");
        assertThat(secondLogin.machineCode()).isEqualTo("MACHINE-B");
        assertThat(account.getBoundMachineCode()).isNull();
        assertThat(account.getActiveSessionId()).isNotBlank().isNotEqualTo(firstSessionId);

        assertThatThrownBy(() -> service.heartbeat("Bearer " + firstLogin.token()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("账号已在其他设备登录，当前登录已失效，请重新登录");

        assertThat(service.heartbeat("Bearer " + secondLogin.token()).online()).isTrue();
    }

    private static FrontLoginRequest loginRequest(String machineCode) {
        FrontLoginRequest request = new FrontLoginRequest();
        request.setAccount("user@example.com");
        request.setPassword("Aa123456!");
        request.setMachineCode(machineCode);
        request.setNetworkIp("127.0.0.1");
        request.setLoginRegion("测试地区");
        return request;
    }
}
