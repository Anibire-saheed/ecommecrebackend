package com.ethica.marketplace.util;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

// Generic HMAC-SHA256 webhook signature verification. This is a WORKING
// pattern, not any specific gateway's actual scheme — Paystack, Flutterwave,
// Stripe etc. each sign their webhook payloads differently (different hash
// algorithm, different header name, usually signing the raw request body
// rather than a field-by-field string). Wiring a real gateway means reading
// THEIR docs and matching their exact signing scheme — this class gives you
// the HMAC primitive to do that with, and PaymentWebhookController shows the
// wiring pattern end-to-end for a generic/same-system caller.
@Component
public class WebhookSignatureUtil {

    public String hmacSha256Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute webhook signature", e);
        }
    }

    public boolean matches(String secret, String data, String providedSignatureHex) {
        if (providedSignatureHex == null) {
            return false;
        }
        String expected = hmacSha256Hex(secret, data);
        // constant-time-ish compare via MessageDigest.isEqual avoids a timing
        // side-channel that a simple String.equals could leak
        return java.security.MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignatureHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
