package com.daena.backend.order.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * Generates HMAC-SHA256 access tokens for guest order tracking.
 * Token = HMAC-SHA256(ORDER_TOKEN_SECRET, orderNumber + ":" + email)
 */
@Component
public class OrderAccessTokenGenerator {

    @Value("${app.order.token.secret:DEFAULT_SECRET_CHANGE_IN_PRODUCTION}")
    private String secret;

    public String generate(String orderNumber, String email) {
        try {
            String payload = orderNumber + ":" + email.toLowerCase().trim();
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate order access token", e);
        }
    }

    public boolean verify(String orderNumber, String email, String token) {
        String expected = generate(orderNumber, email);
        return expected.equals(token);
    }
}
