package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.entity.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String email;
    private String phone;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private boolean marketingConsent;
    private boolean termsAccepted;
    private Role role;
    private UserStatus status;
    private boolean emailVerified;
    private boolean phoneVerified;
    private boolean twoFactorEnabled;
    private boolean twoFactorConfigured;
    private boolean onboardingCompleted;

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .phone(user.getPhone())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .birthDate(user.getBirthDate())
                .marketingConsent(user.isMarketingConsent())
                .termsAccepted(user.isTermsAccepted())
                .role(user.getRole())
                .status(user.getStatus())
                .emailVerified(user.isEmailVerified())
                .phoneVerified(user.isPhoneVerified())
                .twoFactorEnabled(user.isTwoFactorEnabled())
                .twoFactorConfigured(user.getTotpSecret() != null && !user.getTotpSecret().isBlank())
                .onboardingCompleted(user.isOnboardingCompleted())
                .build();
    }
}
