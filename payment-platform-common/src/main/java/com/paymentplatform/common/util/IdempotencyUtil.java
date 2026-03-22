package com.paymentplatform.common.util;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

public final class IdempotencyUtil {

    private IdempotencyUtil() {}

    public static String computeHash(UUID sourceAccountId, UUID targetAccountId, BigDecimal amount, String clientRef) {
        String input = String.join("|",
                sourceAccountId.toString(),
                targetAccountId.toString(),
                amount.toPlainString(),
                clientRef);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
