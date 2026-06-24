package com.speedemulator.admin.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

@Service
public class PasswordService {
    private static final String MD5_PATTERN = "^[a-fA-F0-9]{32}$";
    private final BCryptPasswordEncoder legacyBcrypt = new BCryptPasswordEncoder();

    public String hash(String rawPassword) {
        return md5(rawPassword == null ? "" : rawPassword);
    }

    public boolean matches(String rawPassword, String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        if (isMd5Hash(passwordHash)) {
            return hash(rawPassword).equalsIgnoreCase(passwordHash);
        }
        if (isLegacyBcrypt(passwordHash)) {
            return legacyBcrypt.matches(rawPassword == null ? "" : rawPassword, passwordHash);
        }
        return false;
    }

    public boolean needsMd5Migration(String passwordHash) {
        return !isMd5Hash(passwordHash);
    }

    public boolean isMd5Hash(String passwordHash) {
        return passwordHash != null && passwordHash.matches(MD5_PATTERN);
    }

    private static boolean isLegacyBcrypt(String passwordHash) {
        return passwordHash.startsWith("$2a$") || passwordHash.startsWith("$2b$") || passwordHash.startsWith("$2y$");
    }

    private static String md5(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02x", item & 0xff));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("MD5 algorithm is not available", ex);
        }
    }
}
