package com.library.web.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public class PasswordUtil {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        return "sha256:" + saltHex + ":" + sha256(saltHex + ":" + password);
    }

    public static boolean verify(String password, String stored) {
        if (stored == null) return false;
        if (stored.startsWith("demo:")) return stored.substring("demo:".length()).equals(password);
        if (!stored.startsWith("sha256:")) return false;
        String[] parts = stored.split(":", 3);
        return parts.length == 3 && MessageDigest.isEqual(
                parts[2].getBytes(StandardCharsets.UTF_8),
                sha256(parts[1] + ":" + password).getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
