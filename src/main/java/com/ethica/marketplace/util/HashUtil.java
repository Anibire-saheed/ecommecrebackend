package com.ethica.marketplace.util;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

// For hashing OTP codes and refresh tokens before storing them — NOT for
// passwords (those use the slower, salted BCryptPasswordEncoder bean instead).
// SHA-256 is appropriate here because these values are high-entropy/short-lived,
// not low-entropy secrets a human chose.
@Component
public class HashUtil {

    public String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    public boolean matches(String raw, String hash) {
        return sha256(raw).equals(hash);
    }
}
