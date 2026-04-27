package com.aerolinea.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class SecurityUtil {
    private SecurityUtil() {}

    public static String sha256(String value) {
        if (value == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception ex) {
            throw new RuntimeException("No fue posible calcular hash SHA-256", ex);
        }
    }
}
