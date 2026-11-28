package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.response.OnboardingStatusResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.VerifyStatus;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.AddressRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.OnboardingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OnboardingServiceImpl implements OnboardingService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    @Override
    public OnboardingStatusResponse getStatus(Long userId) {
        User user = getUser(userId);
        // every address is auto-VERIFIED on creation now (see
        // AddressServiceImpl — no OTP/verification step anymore), so this is
        // effectively just "has at least one address"
        boolean hasVerifiedAddress = addressRepository.findByUserId(userId).stream()
                .anyMatch(a -> a.getVerifyStatus() == VerifyStatus.VERIFIED);

        return OnboardingStatusResponse.builder()
                .emailVerified(user.isEmailVerified())
                .hasVerifiedAddress(hasVerifiedAddress)
                .onboardingCompleted(user.isOnboardingCompleted())
                .build();
    }

    @Override
    @Transactional
    public UserResponse completeOnboarding(Long userId) {
        User user = getUser(userId);

        if (!user.isEmailVerified()) {
            throw new IllegalStateException("Verify your email before completing onboarding");
        }
        boolean hasVerifiedAddress = addressRepository.findByUserId(userId).stream()
                .anyMatch(a -> a.getVerifyStatus() == VerifyStatus.VERIFIED);
        if (!hasVerifiedAddress) {
            throw new IllegalStateException("Add and verify at least one address before completing onboarding");
        }

        user.setOnboardingCompleted(true);
        user = userRepository.save(user);

        return UserResponse.fromEntity(user);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
