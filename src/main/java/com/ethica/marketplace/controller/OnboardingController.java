package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.OnboardingStatusResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.OnboardingService;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Works for any authenticated user, but is meant for the BUYER post-signup
// flow: signup -> verify email -> add + verify an address -> call /complete.
// A frontend can poll /status to drive an onboarding checklist UI.
@RestController
@RequestMapping("/api/buyer/onboarding")
@RequiredArgsConstructor
@Tag(name = "Buyer Onboarding", description = "Buyer onboarding checklist status and completion.")
@SecurityRequirement(name = "bearerAuth")
public class OnboardingController {

    private final OnboardingService onboardingService;

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<OnboardingStatusResponse>> getMyOnboardingStatus() {
        OnboardingStatusResponse status = onboardingService.getStatus(SecurityUtil.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("OK", status));
    }

    @PostMapping("/complete")
    public ResponseEntity<ApiResponse<UserResponse>> completeBuyerOnboarding() {
        UserResponse user = onboardingService.completeOnboarding(SecurityUtil.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Onboarding complete", user));
    }
}
