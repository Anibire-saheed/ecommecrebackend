package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.config.RateLimiterService;
import com.ethica.marketplace.dto.request.ChangeEmailRequest;
import com.ethica.marketplace.dto.request.ChangePasswordRequest;
import com.ethica.marketplace.dto.request.ChangePhoneRequest;
import com.ethica.marketplace.dto.request.RequestContactChangeOtpRequest;
import com.ethica.marketplace.dto.request.UpdateProfileRequest;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.RateLimitExceededException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.RefreshTokenRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.OtpService;
import com.ethica.marketplace.service.UserService;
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
        verifyPassword(user, request.getCurrentPassword());

        if (!rateLimiterService.tryConsumeOtpRequest(user.getEmail())) {
            throw new RateLimitExceededException("Too many requests for this email — try again in a few minutes");
        }
        otpService.issueOtp(user, OtpPurpose.CONTACT_CHANGE);
    }

    @Override
    @Transactional
    public UserResponse changeEmail(Long userId, ChangeEmailRequest request) {
        User user = getUser(userId);
        verifyPassword(user, request.getCurrentPassword());
        otpService.validateAndConsume(user, request.getOtpCode(), OtpPurpose.CONTACT_CHANGE);

        if (!request.getNewEmail().equals(user.getEmail()) && userRepository.existsByEmail(request.getNewEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        user.setEmail(request.getNewEmail());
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
        verifyPassword(user, request.getCurrentPassword());
        otpService.validateAndConsume(user, request.getOtpCode(), OtpPurpose.CONTACT_CHANGE);

        if (!request.getNewPhone().equals(user.getPhone()) && userRepository.existsByPhone(request.getNewPhone())) {
            throw new DuplicateResourceException("This phone number is already in use");
        }

        user.setPhone(request.getNewPhone());
        user.setPhoneVerified(false);
        user = userRepository.save(user);

        return UserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public UserResponse setTwoFactorEnabled(Long userId, boolean enabled, String currentPassword) {
        User user = getUser(userId);
        verifyPassword(user, currentPassword);
        user.setTwoFactorEnabled(enabled);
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
