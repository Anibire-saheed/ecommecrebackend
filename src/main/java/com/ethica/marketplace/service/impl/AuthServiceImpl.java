package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.ForgotPasswordRequest;
import com.ethica.marketplace.dto.request.LoginRequest;
import com.ethica.marketplace.dto.request.RefreshTokenRequest;
import com.ethica.marketplace.dto.request.ResetPasswordRequest;
import com.ethica.marketplace.dto.request.SignupRequest;
import com.ethica.marketplace.dto.request.Verify2faRequest;
import com.ethica.marketplace.dto.request.VerifyOtpRequest;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.Cart;
import com.ethica.marketplace.entity.OtpVerification;
import com.ethica.marketplace.entity.RefreshToken;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.CartStatus;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.entity.enums.UserStatus;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.InvalidOtpException;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.CartRepository;
import com.ethica.marketplace.repository.RefreshTokenRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.config.JwtService;
import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.service.AddressService;
import com.ethica.marketplace.service.AuthService;
import com.ethica.marketplace.service.TokenIssuanceService;
import com.ethica.marketplace.service.OtpService;
import com.ethica.marketplace.util.HashUtil;
import com.ethica.marketplace.util.TotpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenIssuanceService tokenIssuanceService;
    private final OtpService otpService;
    private final HashUtil hashUtil;
    private final RateLimiterService rateLimiterService;
    private final JwtService jwtService;
    private final TotpUtil totpUtil;
    private final AddressService addressService;

    @Override
    @Transactional
    public UserResponse signup(SignupRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalStateException("Password and confirm password do not match");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (!rateLimiterService.tryConsumeOtpRequest(request.getEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }

        User user = User.builder()
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(com.ethica.marketplace.entity.enums.Role.BUYER)
                .status(UserStatus.PENDING_VERIFICATION)
                .build();
        user = userRepository.save(user);

        // every user gets a cart on creation — simplest way to guarantee one exists later
        Cart cart = Cart.builder().user(user).status(CartStatus.ACTIVE).build();
        cartRepository.save(cart);

        otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION);

        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidOtpException("Invalid email or code"));

        OtpVerification otp = otpService.validateAndConsume(user, request.getCode(), request.getPurpose());

        switch (otp.getPurpose()) {
            case EMAIL_VERIFICATION -> {
                user.setEmailVerified(true);
                user.setStatus(UserStatus.ACTIVE);
                userRepository.save(user);
                return tokenIssuanceService.issueNewSession(user);
            }
            case PHONE_VERIFICATION -> {
                user.setPhoneVerified(true);
                userRepository.save(user);
            }
            case PASSWORD_RESET -> {
                // code is now marked used; frontend should immediately call a
                // "set new password" endpoint using this verified session
            }
            // ADDRESS_VERIFICATION is no longer used anywhere — addresses are
            // accepted on input, no OTP step (see AddressServiceImpl) — but the
            // enum value stays for backward compatibility with old OTP rows.
            default -> { }
        }
        return null;
    }

    @Override
    @Transactional
    public void resendOtp(String email, OtpPurpose purpose, String twoFactorToken) {
        String targetEmail = email;
        OtpPurpose targetPurpose = purpose;

        if ((targetEmail == null || targetEmail.isBlank())
                && twoFactorToken != null && !twoFactorToken.isBlank()) {
            targetEmail = extractEmailFrom2faToken(twoFactorToken);
            if (targetPurpose == null) {
                targetPurpose = OtpPurpose.LOGIN_2FA;
            }
        }
        if (targetEmail == null || targetEmail.isBlank()) {
            throw new IllegalStateException("Email is required");
        }
        if (!rateLimiterService.tryConsumeOtpRequest(targetEmail)) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }
        User user = userRepository.findByEmail(targetEmail)
                .orElseThrow(() -> new InvalidOtpException("No account found with this email"));
        otpService.issueOtp(user, targetPurpose != null ? targetPurpose : OtpPurpose.EMAIL_VERIFICATION);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, String clientIp) {
        User user = authenticateUser(request, clientIp);
        if (request.getCode() == null || request.getCode().isBlank()) {
            otpService.issueOtp(user, OtpPurpose.LOGIN_2FA);
            String twoFactorToken = jwtService.generateTwoFactorToken(user.getEmail(), user.getId());
            return AuthResponse.builder()
                    .twoFactorRequired(user.isTwoFactorEnabled())
                    .twoFactorToken(twoFactorToken)
                    .user(UserResponse.fromEntity(user))
                    .build();
        }
        return completeLoginVerification(user, request.getCode(), request.getTotpCode());
    }

    @Override
    @Transactional
    public AuthResponse verify2fa(Verify2faRequest request) {
        String email = resolve2faEmail(request);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidOtpException("Invalid email or code"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is not active");
        }
        return completeLoginVerification(user, request.getCode(), request.getTotpCode());
    }

    private AuthResponse completeLoginVerification(User user, String emailCode, String totpCode) {
        otpService.validateAndConsume(user, emailCode, OtpPurpose.LOGIN_2FA);
        if (user.isTwoFactorEnabled() && !totpUtil.verifyCode(user.getTotpSecret(), totpCode)) {
            throw new InvalidOtpException("Invalid or missing Google Authenticator code");
        }
        return tokenIssuanceService.issueNewSession(user);
    }

    private String resolve2faEmail(Verify2faRequest request) {
        if (request.getTwoFactorToken() != null && !request.getTwoFactorToken().isBlank()) {
            return extractEmailFrom2faToken(request.getTwoFactorToken());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            return request.getEmail();
        }
        throw new IllegalStateException("Email or twoFactorToken is required");
    }

    private String extractEmailFrom2faToken(String twoFactorToken) {
        try {
            if (!"2fa".equals(jwtService.extractTokenType(twoFactorToken))
                    || jwtService.isTokenExpired(twoFactorToken)) {
                throw new UnauthorizedException("Invalid or expired 2FA token");
            }
            return jwtService.extractEmail(twoFactorToken);
        } catch (UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new UnauthorizedException("Invalid or expired 2FA token");
        }
    }

    @Override
    @Transactional
    public AuthResponse adminLogin(LoginRequest request, String clientIp) {
        User user = authenticateUser(request, clientIp);
        if (user.getRole() != com.ethica.marketplace.entity.enums.Role.ADMIN) {
            throw new UnauthorizedException("Access denied — admin account required");
        }
        return tokenIssuanceService.issueNewSession(user);
    }

    private User authenticateUser(LoginRequest request, String clientIp) {
        // Checked before anything else touches the DB. Two independent
        // locks: per-email (brute force against ONE account) and per-IP
        // (credential stuffing — many different accounts, few attempts each,
        // from one source, which the per-email check alone would never
        // catch). See RateLimiterService for why both exist.
        if (rateLimiterService.isLoginLocked(request.getEmail())) {
            throw new RateLimitExceededException(
                    "Too many failed login attempts — try again in 15 minutes");
        }
        if (rateLimiterService.isIpLocked(clientIp)) {
            throw new RateLimitExceededException(
                    "Too many failed login attempts from this network — try again in 15 minutes");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    rateLimiterService.recordLoginFailure(request.getEmail());
                    rateLimiterService.recordLoginFailureForIp(clientIp);
                    return new UnauthorizedException("Invalid email or password");
                });

        // check status BEFORE calling authenticate() — UserPrincipal.isEnabled()
        // returns false for non-ACTIVE accounts, which makes Spring Security throw
        // DisabledException (not BadCredentialsException) from authenticate() below.
        // Checking here first gives a clearer, correctly-caught error message.
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is not active — verify your email first");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (AuthenticationException e) {
            rateLimiterService.recordLoginFailure(request.getEmail());
            rateLimiterService.recordLoginFailureForIp(clientIp);
            throw new UnauthorizedException("Invalid email or password");
        }

        rateLimiterService.clearLoginAttempts(request.getEmail());
        return user;
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String tokenHash = hashUtil.sha256(request.getRefreshToken());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Refresh token expired — please log in again");
        }

        // rotate: revoke the old refresh token, issue a brand new pair within
        // the SAME session — rotateSession enforces the absolute session
        // ceiling (app.jwt.absolute-session-max-days), capping the new
        // token's expiry and eventually refusing to rotate at all once that
        // ceiling passes, however often this endpoint gets called
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return tokenIssuanceService.rotateSession(stored);
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        String tokenHash = hashUtil.sha256(request.getRefreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(t -> {
            t.setRevoked(true);
            refreshTokenRepository.save(t);
        });
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        // Rate-limit check happens BEFORE the existence lookup below, and
        // deliberately — that keeps the 429 behavior identical whether or not
        // the email is registered, preserving the no-enumeration-leak
        // property this endpoint already had (same reasoning as why success
        // is reported unconditionally further down).
        if (!rateLimiterService.tryConsumeOtpRequest(request.getEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }
        // deliberately does not throw if the email doesn't exist — avoids
        // leaking which emails are registered to anyone probing this endpoint
        userRepository.findByEmail(request.getEmail())
                .ifPresent(user -> otpService.issueOtp(user, OtpPurpose.PASSWORD_RESET));
    }

    @Override
    @Transactional
    public void adminForgotPassword(ForgotPasswordRequest request) {
        if (!rateLimiterService.tryConsumeOtpRequest(request.getEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }
        userRepository.findByEmail(request.getEmail())
                .filter(user -> user.getRole() == com.ethica.marketplace.entity.enums.Role.ADMIN)
                .ifPresent(user -> otpService.issueOtp(user, OtpPurpose.PASSWORD_RESET));
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        performPasswordReset(request, false);
    }

    @Override
    @Transactional
    public void adminResetPassword(ResetPasswordRequest request) {
        performPasswordReset(request, true);
    }

    private void performPasswordReset(ResetPasswordRequest request, boolean adminOnly) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalStateException("New password and confirm password do not match");
        }

        User user = otpService.validateAndConsume(request.getCode(), OtpPurpose.PASSWORD_RESET).getUser();
        if (adminOnly && user.getRole() != com.ethica.marketplace.entity.enums.Role.ADMIN) {
            throw new UnauthorizedException("Access denied — admin account required");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        // this is also how a STAFF account (created with an unusable random
        // password by SellerService's sibling, StaffServiceImpl) sets its
        // real password on first login
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
            user.setEmailVerified(true);
        }
        userRepository.save(user);

        // revoke every existing refresh token — a password reset should log
        // out any session a potential attacker may have had. No explicit
        // save() needed: these are managed entities inside this @Transactional
        // method, so the setter change is flushed automatically on commit.
        refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId())
                .forEach(t -> t.setRevoked(true));
    }

}
