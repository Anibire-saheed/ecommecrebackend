package com.ethica.marketplace.validation;

public final class PasswordRules {
    public static final String STRONG_PASSWORD_REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,}$";
    public static final String STRONG_PASSWORD_MESSAGE =
            "Password must be at least 8 characters and include uppercase, lowercase, number, and special character";

    private PasswordRules() { }
}
