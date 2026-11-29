package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.*;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.service.AuthService;
import com.ethica.marketplace.service.TurnstileService;
import com.ethica.marketplace.service.UserService;
import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.util.ClientIpUtil;
import com.ethica.marketplace.validation.TurnstileRequired;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import jakarta.validation.groups.Default;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Signup, OTP verification, login, token refresh, password reset. All public.")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final TurnstileService turnstileService;
    private final jakarta.validation.Validator validator;
    private final RateLimiterService rateLimiterService;

    @Value("${app.turnstile.enabled:true}")
    private boolean turnstileEnabled;

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<UserResponse>> signup(
            @RequestBody SignupRequest request, HttpServletRequest httpRequest) {
        validate(request);
        turnstileService.verifyToken(request.getTurnstileToken(),
                ClientIpUtil.extractClientIp(httpRequest), "signup");
        UserResponse user = authService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account created — check your email for a verification code", user));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        AuthResponse response = authService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.success("Verified successfully", response));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<Void>> resendOtp(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) OtpPurpose purpose,
            @RequestBody(required = false) ResendOtpRequest request) {
        String resolvedEmail = (email != null && !email.isBlank())
                ? email
                : (request != null ? request.getEmail() : null);
        OtpPurpose resolvedPurpose = purpose != null
                ? purpose
                : (request != null ? request.getPurpose() : null);
        String twoFactorToken = request != null ? request.getTwoFactorToken() : null;
        authService.resendOtp(resolvedEmail, resolvedPurpose, twoFactorToken);
        return ResponseEntity.ok(ApiResponse.success("A new code has been sent"));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        validate(request);
        turnstileService.verifyToken(request.getTurnstileToken(),
                ClientIpUtil.extractClientIp(httpRequest), "login");
        AuthResponse response = authService.login(request, ClientIpUtil.extractClientIp(httpRequest));
        String message = (response.getAccessToken() != null)
                ? "Login successful"
                : "Verification code sent to your email";
        return ResponseEntity.ok(ApiResponse.success(message, response));
    }

    @PostMapping("/verify-2fa")
    public ResponseEntity<ApiResponse<AuthResponse>> verify2fa(@Valid @RequestBody Verify2faRequest request) {
        AuthResponse response = authService.verify2fa(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    private void validate(Object request) {
        var violations = turnstileEnabled
                ? validator.validate(request, Default.class, TurnstileRequired.class)
                : validator.validate(request, Default.class);
        if (!violations.isEmpty()) {
            throw new jakarta.validation.ConstraintViolationException(violations);
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.success("Logged out"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        // always the same message, whether or not the email exists — avoids
        // leaking which emails are registered
        return ResponseEntity.ok(ApiResponse.success("If that email exists, a reset code has been sent"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiterService.tryConsumePasswordResetAttempt(ClientIpUtil.extractClientIp(httpRequest))) {
            throw new RateLimitExceededException("Too many password reset attempts — try again later");
        }
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password updated — please log in again"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Password changed"));
    }
}
