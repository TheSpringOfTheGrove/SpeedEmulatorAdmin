package com.speedemulator.admin.controller.api;

import com.speedemulator.admin.dto.ApiResponse;
import com.speedemulator.admin.dto.BankUserInfoRequest;
import com.speedemulator.admin.dto.BankUserInfoResponse;
import com.speedemulator.admin.dto.FrontLoginResponse;
import com.speedemulator.admin.service.BankUserInfoService;
import com.speedemulator.admin.service.FrontLoginService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/front/bank-users")
public class FrontBankUserApiController {
    private final FrontLoginService frontLoginService;
    private final BankUserInfoService bankUserInfoService;

    public FrontBankUserApiController(FrontLoginService frontLoginService, BankUserInfoService bankUserInfoService) {
        this.frontLoginService = frontLoginService;
        this.bankUserInfoService = bankUserInfoService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BankUserInfoResponse>> create(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @Valid @RequestBody BankUserInfoRequest request) {
        try {
            FrontLoginResponse session = frontLoginService.validateToken(authorizationHeader);
            return ResponseEntity.ok(ApiResponse.ok(bankUserInfoService.create(request, session)));
        } catch (IllegalArgumentException ex) {
            return toErrorResponse(ex);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BankUserInfoResponse>> update(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody BankUserInfoRequest request) {
        try {
            FrontLoginResponse session = frontLoginService.validateToken(authorizationHeader);
            return ResponseEntity.ok(ApiResponse.ok(bankUserInfoService.update(id, request, session)));
        } catch (IllegalArgumentException ex) {
            return toErrorResponse(ex);
        }
    }

    @PostMapping("/{id}")
    public ResponseEntity<ApiResponse<BankUserInfoResponse>> updateByPost(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody BankUserInfoRequest request) {
        return update(authorizationHeader, id, request);
    }

    private static ResponseEntity<ApiResponse<BankUserInfoResponse>> toErrorResponse(IllegalArgumentException ex) {
        String message = ex.getMessage();
        int status = 400;
        if (message != null && message.contains("未授权")) {
            status = 403;
        } else if (message != null && message.contains("不支持")) {
            status = 403;
        } else if (message != null && (message.contains("Token")
                || message.contains("登录已失效")
                || message.contains("账号不存在或已停用"))) {
            status = 401;
        }
        return ResponseEntity.status(status).body(ApiResponse.fail(message));
    }
}
