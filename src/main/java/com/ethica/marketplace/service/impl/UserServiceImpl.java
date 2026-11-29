package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.config.JwtService;
import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.dto.request.ChangeEmailRequest;
import com.ethica.marketplace.dto.request.ChangePasswordRequest;
import com.ethica.marketplace.dto.request.ChangePhoneRequest;
import com.ethica.marketplace.dto.request.PersonalDetailsRequest;
import com.ethica.marketplace.dto.request.RequestContactChangeOtpRequest;
import com.ethica.marketplace.dto.request.UpdateProfileRequest;
import com.ethica.marketplace.dto.request.VerifyContactChangeOtpRequest;
import com.ethica.marketplace.dto.request.VerifyNewEmailRequest;
import com.ethica.marketplace.dto.response.ContactChangeTokenResponse;
import com.ethica.marketplace.dto.response.TwoFactorSetupResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.InvalidOtpException;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.RefreshTokenRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.AddressService;
import com.ethica.marketplace.service.OtpService;
import com.ethica.marketplace.service.UserService;
import com.ethica.marketplace.util.TotpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final RateLimiterService rateLimiterService;
    private final TotpUtil totpUtil;
    private final JwtService jwtService;
    private final AddressService addressService;

    @Override
    public UserResponse getMe(Long userId) {
        return UserResponse.fromEntity(getUser(userId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getUser(userId);

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }

        user = userRepository.save(user);
        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse completePersonalDetails(Long userId, PersonalDetailsRequest request) {
        User user = getUser(userId);

        if (!request.getPhone().equals(user.getPhone()) && userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("This phone number is already in use");
        }

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setBirthDate(request.getBirthDate());
        user.setPhone(request.getPhone());
        user.setTermsAccepted(request.isTermsAccepted());
        user.setMarketingConsent(request.isMarketingConsent());
        user = userRepository.save(user);

        if (request.getAddress() != null) {
            request.getAddress().setDefaultAddress(true);
            addressService.addAddress(user.getId(), request.getAddress());
        }

        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getUser(userId);
        verifyPassword(user, request.getCurrentPassword());

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // log out every other session — same reasoning as the OTP-based reset flow
        refreshTokenRepository.findByUserIdAndRevokedFalse(userId)
                .forEach(t -> t.setRevoked(true));
    }

    @Override
    @Transactional
    public void requestContactChangeOtp(Long userId, RequestContactChangeOtpRequest request) {
        User user = getUser(userId);
        boolean hasOldEmail = request.getOldEmail() != null && !request.getOldEmail().isBlank();
        boolean hasPassword = request.getCurrentPassword() != null && !request.getCurrentPassword().isBlank();

        if (!hasOldEmail && !hasPassword) {
            throw new IllegalStateException("Old email is required");
        }
        if (hasOldEmail && !user.getEmail().equalsIgnoreCase(request.getOldEmail().trim())) {
            throw new UnauthorizedException("Old email does not match your account");
        }
        if (hasPassword) {
            verifyPassword(user, request.getCurrentPassword());
        }

        if (!rateLimiterService.tryConsumeOtpRequest(user.getEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }
        otpService.issueOtp(user, OtpPurpose.CONTACT_CHANGE);
    }

    @Override
    @Transactional
    public ContactChangeTokenResponse verifyContactChangeOtp(Long userId, VerifyContactChangeOtpRequest request) {
        User user = getUser(userId);
        otpService.validateAndConsume(user, request.getOtpCode(), OtpPurpose.CONTACT_CHANGE);
        String token = jwtService.generateContactChangeToken(user.getEmail(), user.getId());
        return ContactChangeTokenResponse.builder()
                .contactChangeToken(token)
                .build();
    }

    @Override
    @Transactional
    public UserResponse changeEmail(Long userId, ChangeEmailRequest request) {
        User user = getUser(userId);
        verifyContactChangeToken(userId, request.getContactChangeToken());

        if (!request.getNewEmail().equals(request.getConfirmEmail())) {
            throw new IllegalStateException("New email and confirm email do not match");
        }
        if (request.getNewEmail().equals(user.getEmail())) {
            throw new IllegalStateException("New email must be different from your current email");
        }
        if (userRepository.existsByEmail(request.getNewEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (!rateLimiterService.tryConsumeOtpRequest(request.getNewEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }

        user.setPendingEmail(request.getNewEmail());
        user = userRepository.save(user);
        otpService.issueOtpToEmail(user, request.getNewEmail(), OtpPurpose.NEW_EMAIL_VERIFICATION);

        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse verifyNewEmail(Long userId, VerifyNewEmailRequest request) {
        User user = getUser(userId);
        String pendingEmail = user.getPendingEmail();
        if (pendingEmail == null || pendingEmail.isBlank()) {
            throw new IllegalStateException("No pending email change found");
        }

        otpService.validateAndConsume(user, request.getOtpCode(), OtpPurpose.NEW_EMAIL_VERIFICATION);

        if (userRepository.existsByEmail(pendingEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        user.setEmail(pendingEmail);
        user.setPendingEmail(null);
        user.setEmailVerified(true);
        user = userRepository.save(user);

        // Existing JWTs carry the old email as subject, so revoke refresh tokens.
        refreshTokenRepository.findByUserIdAndRevokedFalse(userId)
                .forEach(t -> t.setRevoked(true));

        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse changePhone(Long userId, ChangePhoneRequest request) {
        User user = getUser(userId);
        verifyContactChangeToken(userId, request.getContactChangeToken());

        if (!request.getNewPhone().equals(user.getPhone()) && userRepository.existsByPhone(request.getNewPhone())) {
            throw new DuplicateResourceException("This phone number is already in use");
        }

        user.setPhone(request.getNewPhone());
        user.setPhoneVerified(false);
        user = userRepository.save(user);

        return UserResponse.fromEntity(user);
    }

    private void verifyContactChangeToken(Long userId, String token) {
        try {
            if (!"contact_change".equals(jwtService.extractTokenType(token))
                    || jwtService.isTokenExpired(token)
                    || !userId.equals(jwtService.extractUserId(token))) {
                throw new UnauthorizedException("Invalid or expired contact change token");
            }
        } catch (UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new UnauthorizedException("Invalid or expired contact change token");
        }
    }

    @Override
    @Transactional
    public TwoFactorSetupResponse setupTwoFactor(Long userId) {
        User user = getUser(userId);
        String secret = user.getTotpSecret();
        if (secret == null || secret.isBlank()) {
            secret = totpUtil.generateSecret();
            user.setTotpSecret(secret);
            userRepository.save(user);
        }
        String uri = totpUtil.buildOtpAuthUri("EthicaMarketplace", user.getEmail(), secret);
        return TwoFactorSetupResponse.builder()
                .secret(secret)
                .otpAuthUri(uri)
                .build();
    }

    @Override
    @Transactional
    public UserResponse enableTwoFactor(Long userId, String currentPassword, String totpCode) {
        User user = getUser(userId);
        verifyPassword(user, currentPassword);
        if (user.getTotpSecret() == null || user.getTotpSecret().isBlank()) {
            throw new IllegalStateException("Call /2fa/setup first to generate a Google Authenticator secret");
        }
        if (!totpUtil.verifyCode(user.getTotpSecret(), totpCode)) {
            throw new InvalidOtpException("Invalid Google Authenticator code");
        }
        user.setTwoFactorEnabled(true);
        return UserResponse.fromEntity(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse disableTwoFactor(Long userId, String currentPassword) {
        User user = getUser(userId);
        verifyPassword(user, currentPassword);
        user.setTwoFactorEnabled(false);
        return UserResponse.fromEntity(userRepository.save(user));
    }

    private void verifyPassword(User user, String rawPassword) {
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new UnauthorizedException("Current password is incorrect");
        }
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
