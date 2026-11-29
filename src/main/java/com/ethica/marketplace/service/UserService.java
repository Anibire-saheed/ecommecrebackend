package com.ethica.marketplace.service;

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

public interface UserService {
    UserResponse getMe(Long userId);
    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
    UserResponse completePersonalDetails(Long userId, PersonalDetailsRequest request);
    void changePassword(Long userId, ChangePasswordRequest request);
    void requestContactChangeOtp(Long userId, RequestContactChangeOtpRequest request);
    ContactChangeTokenResponse verifyContactChangeOtp(Long userId, VerifyContactChangeOtpRequest request);
    UserResponse changeEmail(Long userId, ChangeEmailRequest request);
    UserResponse verifyNewEmail(Long userId, VerifyNewEmailRequest request);
    UserResponse changePhone(Long userId, ChangePhoneRequest request);
    TwoFactorSetupResponse setupTwoFactor(Long userId);
    UserResponse enableTwoFactor(Long userId, String currentPassword, String totpCode);
    UserResponse disableTwoFactor(Long userId, String currentPassword);
}
