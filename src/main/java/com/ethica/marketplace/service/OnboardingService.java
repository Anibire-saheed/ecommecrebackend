package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.response.OnboardingStatusResponse;
import com.ethica.marketplace.dto.response.UserResponse;

public interface OnboardingService {
    OnboardingStatusResponse getStatus(Long userId);
    // marks onboarding complete once requirements are met (verified email +
    // at least one verified address); throws IllegalStateException otherwise
    UserResponse completeOnboarding(Long userId);
}
