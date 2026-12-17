package com.speedemulator.admin.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.speedemulator.admin.dto.JwtClaims;
import com.speedemulator.admin.entity.FrontAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JwtService {
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final ZoneId ZONE_ID = ZoneId.systemDefault();

    private final ObjectMapper objectMapper;
    private final String jwtSecret;

    public JwtService(ObjectMapper objectMapper, @Value("${speed-emulator.jwt-secret:change-this-speed-emulator-jwt-secret}") String jwtSecret) {
        this.objectMapper = objectMapper;
        this.jwtSecret = jwtSecret;
    }

    public String generate(FrontAccount account, String machineCode, String sessionId, LocalDateTime expiresAt) {
        try {
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("alg", "HS256");
            header.put("typ", "JWT");

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", account.getId().toString());
            payload.put("accountId", account.getId());
            payload.put("account", account.getAccount());
            payload.put("machineCode", machineCode);
            payload.put("sessionId", sessionId);
            payload.put("iat", Instant.now().getEpochSecond());
            payload.put("exp", expiresAt.atZone(ZONE_ID).toEpochSecond());

            String unsigned = base64Url(objectMapper.writeValueAsBytes(header)) + "." + base64Url(objectMapper.writeValueAsBytes(payload));
            return unsigned + "." + sign(unsigned);
        } catch (Exception ex) {
            throw new IllegalStateException("JWT 生成失败", ex);
        }
    }

    public JwtClaims verify(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("缺少 JWT Token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("JWT Token 格式错误");
        }

        String unsigned = parts[0] + "." + parts[1];
        if (!MessageDigest.isEqual(sign(unsigned).getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("JWT Token 签名无效");
        }

        try {
            Map<String, Object> payload = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[1]), new TypeReference<>() {
            });
            long exp = ((Number) payload.get("exp")).longValue();
            if (Instant.now().getEpochSecond() >= exp) {
                throw new IllegalArgumentException("JWT Token 已过期");
            }

            Long accountId = ((Number) payload.get("accountId")).longValue();
            String account = (String) payload.get("account");
            String machineCode = (String) payload.get("machineCode");
            String sessionId = (String) payload.get("sessionId");
            LocalDateTime expiresAt = LocalDateTime.ofInstant(Instant.ofEpochSecond(exp), ZONE_ID);
            return new JwtClaims(accountId, account, machineCode, sessionId, expiresAt);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("JWT Token 解析失败", ex);
        }
    }

    private String sign(String unsigned) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return base64Url(mac.doFinal(unsigned.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("JWT 签名失败", ex);
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
