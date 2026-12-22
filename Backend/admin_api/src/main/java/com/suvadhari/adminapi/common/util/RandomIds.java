package com.suvadhari.adminapi.common.util;

import java.security.SecureRandom;
import java.util.Base64;

/** Cryptographically secure random identifiers, tokens and codes. */
public final class RandomIds {

    private static final SecureRandom RANDOM = new SecureRandom();

    private RandomIds() {
    }

    /** 256-bit URL-safe token, used for refresh tokens. */
    public static String urlSafeToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Six-digit numeric code for e-mail verification. */
    public static String sixDigitCode() {
        return String.valueOf(100_000 + RANDOM.nextInt(900_000));
    }
}
