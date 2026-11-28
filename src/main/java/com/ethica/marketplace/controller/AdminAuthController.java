package com.ethica.marketplace.controller;

import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.dto.request.ChangePasswordRequest;
import com.ethica.marketplace.dto.request.ForgotPasswordRequest;
import com.ethica.marketplace.dto.request.LoginRequest;
import com.ethica.marketplace.dto.request.ResetPasswordRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.service.AuthService;
import com.ethica.marketplace.service.TurnstileService;
import com.ethica.marketplace.service.UserService;
import com.ethica.marketplace.util.ClientIpUtil;
import com.ethica.marketplace.validation.TurnstileRequired;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
@Tag(name = "Admin Auth", description = "Admin login, forgot/reset password, and change password.")
public class AdminAuthController {

    private final AuthService authService;
    private final UserService userService;
    private final TurnstileService turnstileService;
    private final Validator validator;
    private final RateLimiterService rateLimiterService;

    @Value("${app.turnstile.enabled:true}")
    private boolean turnstileEnabled;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        validate(request);
        String clientIp = ClientIpUtil.extractClientIp(httpRequest);
        turnstileService.verifyToken(request.getTurnstileToken(), clientIp, "login");
        AuthResponse response = authService.adminLogin(request, clientIp);
        return ResponseEntity.ok(ApiResponse.success("Admin login successful", response));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.adminForgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("If that admin email exists, a reset code has been sent"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request, HttpServletRequest httpRequest) {
        if (!rateLimiterService.tryConsumePasswordResetAttempt(ClientIpUtil.extractClientIp(httpRequest))) {
            throw new RateLimitExceededException("Too many password reset attempts — try again later");
        }
        authService.adminResetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password updated — please log in again"));
    }

    @PostMapping("/change-password")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Password changed"));
    }

    private void validate(Object request) {
        var violations = turnstileEnabled
                ? validator.validate(request, Default.class, TurnstileRequired.class)
                : validator.validate(request, Default.class);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }
}
