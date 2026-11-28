package com.ethica.marketplace.exception;

public class TurnstileVerificationException extends RuntimeException {
    public TurnstileVerificationException(String message) {
        super(message);
    }
}
