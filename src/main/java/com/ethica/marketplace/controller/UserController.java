package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.ChangeEmailRequest;
import com.ethica.marketplace.dto.request.ChangePasswordRequest;
import com.ethica.marketplace.dto.request.ChangePhoneRequest;
import com.ethica.marketplace.dto.request.PersonalDetailsRequest;
import com.ethica.marketplace.dto.request.RequestContactChangeOtpRequest;
import com.ethica.marketplace.dto.request.TwoFactorToggleRequest;
import com.ethica.marketplace.dto.request.UpdateProfileRequest;
import com.ethica.marketplace.dto.request.VerifyContactChangeOtpRequest;
import com.ethica.marketplace.dto.request.VerifyNewEmailRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.ContactChangeTokenResponse;
import com.ethica.marketplace.dto.response.TwoFactorSetupResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Any authenticated user, any role — fetching/editing your own profile isn't
// role-specific. Was previously missing entirely: the only place a UserResponse
// came back was inline in the signup/login response, with no way to re-fetch
// it later (e.g. after an app reload where only tokens are persisted).
@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
@Tag(name = "My Profile", description = "Get/update your own profile, change password. Requires login.")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    @GetMapping("/get-my-profile")
    public ResponseEntity<ApiResponse<UserResponse>> getMe() {
        return ResponseEntity.ok(ApiResponse.success("OK", userService.getMe(SecurityUtil.currentUserId())));
    }

    @PatchMapping("/update-my-profile")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        UserResponse user = userService.updateProfile(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated", user));
    }

    @PostMapping("/personal-details")
    public ResponseEntity<ApiResponse<UserResponse>> completePersonalDetails(
            @Valid @RequestBody PersonalDetailsRequest request) {
        UserResponse user = userService.completePersonalDetails(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Personal details saved", user));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Password changed"));
    }

    @PostMapping("/request-contact-change-otp")
    public ResponseEntity<ApiResponse<Void>> requestContactChangeOtp(
            @Valid @RequestBody RequestContactChangeOtpRequest request) {
        userService.requestContactChangeOtp(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Verification code sent to your current email"));
    }

    @PostMapping("/verify-contact-change-otp")
    public ResponseEntity<ApiResponse<ContactChangeTokenResponse>> verifyContactChangeOtp(
            @Valid @RequestBody VerifyContactChangeOtpRequest request) {
        ContactChangeTokenResponse response = userService.verifyContactChangeOtp(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Verified — proceed to enter your new email or phone", response));
    }

    @PostMapping("/change-email")
    public ResponseEntity<ApiResponse<UserResponse>> changeEmail(@Valid @RequestBody ChangeEmailRequest request) {
        UserResponse user = userService.changeEmail(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Verification code sent to your new email", user));
    }

    @PostMapping("/verify-new-email")
    public ResponseEntity<ApiResponse<UserResponse>> verifyNewEmail(@Valid @RequestBody VerifyNewEmailRequest request) {
        UserResponse user = userService.verifyNewEmail(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Email updated — please log in again with your new email", user));
    }

    @PostMapping("/change-phone")
    public ResponseEntity<ApiResponse<UserResponse>> changePhone(@Valid @RequestBody ChangePhoneRequest request) {
        UserResponse user = userService.changePhone(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Phone number updated", user));
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<ApiResponse<TwoFactorSetupResponse>> setupTwoFactor() {
        TwoFactorSetupResponse setup = userService.setupTwoFactor(SecurityUtil.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Scan the QR URI in Google Authenticator, then confirm with /2fa/enable", setup));
    }

    @PostMapping("/2fa/enable")
    public ResponseEntity<ApiResponse<UserResponse>> enableTwoFactor(
            @Valid @RequestBody TwoFactorToggleRequest request) {
        UserResponse user = userService.enableTwoFactor(
                SecurityUtil.currentUserId(), request.getCurrentPassword(), request.getTotpCode());
        return ResponseEntity.ok(ApiResponse.success("Two-factor authentication enabled", user));
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<ApiResponse<UserResponse>> disableTwoFactor(
            @Valid @RequestBody TwoFactorToggleRequest request) {
        UserResponse user = userService.disableTwoFactor(
                SecurityUtil.currentUserId(), request.getCurrentPassword());
        return ResponseEntity.ok(ApiResponse.success("Two-factor authentication disabled", user));
    }
}
