package com.speedemulator.admin.controller.api;

import com.speedemulator.admin.dto.ApiResponse;
import com.speedemulator.admin.dto.FrontLoginRequest;
import com.speedemulator.admin.dto.FrontLoginResponse;
import com.speedemulator.admin.dto.FrontOnlineStatusResponse;
import com.speedemulator.admin.service.FrontLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/front")
public class FrontAuthApiController {
    private final FrontLoginService frontLoginService;

    public FrontAuthApiController(FrontLoginService frontLoginService) {
        this.frontLoginService = frontLoginService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "SpeedEmulatorAdmin");
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<FrontLoginResponse>> login(@Valid @RequestBody FrontLoginRequest request, HttpServletRequest servletRequest) {
        try {
            return ResponseEntity.ok(ApiResponse.ok(frontLoginService.login(request, servletRequest)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(ex.getMessage()));
        }
    }

    @GetMapping("/session")
    public ResponseEntity<ApiResponse<FrontLoginResponse>> session(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        try {
            return ResponseEntity.ok(ApiResponse.ok(frontLoginService.validateToken(authorizationHeader)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(401).body(ApiResponse.fail(ex.getMessage()));
        }
    }

    @PostMapping({"/online", "/heartbeat"})
    public ResponseEntity<ApiResponse<FrontOnlineStatusResponse>> heartbeat(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        try {
            return ResponseEntity.ok(ApiResponse.ok(frontLoginService.heartbeat(authorizationHeader)));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(401).body(ApiResponse.fail(ex.getMessage()));
        }
    }
}
