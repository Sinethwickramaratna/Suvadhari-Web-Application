package com.suvadhari.adminapi.user;

import java.util.Locale;

/**
 * Credential rules shared by registration, login and password reset.
 * Keep in sync with the client-side checks in Registration.jsx / ResetPassword.jsx.
 */
public final class AccountRules {

    /** 3–30 chars: letters, digits, '.' and '_', starting and ending with a letter or digit. No '@', so it never looks like an e-mail. */
    public static final String USERNAME_REGEX = "^[A-Za-z0-9][A-Za-z0-9._]{1,28}[A-Za-z0-9]$";
    public static final String USERNAME_MESSAGE =
            "Username must be 3-30 characters: letters, numbers, '.' or '_', starting and ending with a letter or number";

    /** At least 8 characters with an upper-case letter, a number and a special character. */
    public static final String PASSWORD_REGEX = "^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$";
    public static final String PASSWORD_MESSAGE =
            "Password must be at least 8 characters and include an uppercase letter, a number and a special character";
    /** BCrypt only uses the first 72 bytes. */
    public static final int PASSWORD_MAX_LENGTH = 72;

    private AccountRules() {
    }

    public static String normalizeUsername(String username) {
        return username == null ? null : username.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean looksLikeEmail(String identifier) {
        return identifier != null && identifier.contains("@");
    }
}
