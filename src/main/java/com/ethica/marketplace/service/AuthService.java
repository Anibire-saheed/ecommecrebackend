package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.*;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.enums.OtpPurpose;

public interface AuthService {
    UserResponse signup(SignupRequest request);
    AuthResponse verifyOtp(VerifyOtpRequest request);
    void resendOtp(String email, OtpPurpose purpose, String twoFactorToken);
    // clientIp is used only for the credential-stuffing IP lockout (see
    // RateLimiterService/ClientIpUtil) — never stored, never logged elsewhere.
    AuthResponse login(LoginRequest request, String clientIp);
    AuthResponse verify2fa(Verify2faRequest request);
    AuthResponse adminLogin(LoginRequest request, String clientIp);
    AuthResponse refreshToken(RefreshTokenRequest request);
    void logout(RefreshTokenRequest request);
    void forgotPassword(ForgotPasswordRequest request);
    void adminForgotPassword(ForgotPasswordRequest request);
    void resetPassword(ResetPasswordRequest request);
    void adminResetPassword(ResetPasswordRequest request);
}
