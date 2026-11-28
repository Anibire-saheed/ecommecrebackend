package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.config.JwtService;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.RefreshToken;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.RefreshTokenRepository;
import com.ethica.marketplace.service.TokenIssuanceService;
import com.ethica.marketplace.util.HashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TokenIssuanceServiceImpl implements TokenIssuanceService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final HashUtil hashUtil;

    @Value("${app.jwt.absolute-session-max-days:30}")
    private int absoluteSessionMaxDays;

    @Override
    @Transactional
    public AuthResponse issueNewSession(User user) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime slidingExpiry = now.plusSeconds(jwtService.getRefreshTokenExpiryMs() / 1000);
        // a fresh session's sliding window can't exceed the absolute ceiling
        // either, in case someone configures a refresh-token TTL longer than
        // the absolute max — the shorter of the two always wins
        LocalDateTime absoluteCeiling = now.plusDays(absoluteSessionMaxDays);
        LocalDateTime expiresAt = slidingExpiry.isBefore(absoluteCeiling) ? slidingExpiry : absoluteCeiling;

        return issue(user, now, expiresAt);
    }

    @Override
    @Transactional
    public AuthResponse rotateSession(RefreshToken oldToken) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime absoluteCeiling = oldToken.getSessionStartedAt().plusDays(absoluteSessionMaxDays);

        if (!absoluteCeiling.isAfter(now)) {
            throw new UnauthorizedException(
                    "Your session has reached its maximum length — please log in again");
        }

        LocalDateTime slidingExpiry = now.plusSeconds(jwtService.getRefreshTokenExpiryMs() / 1000);
        LocalDateTime expiresAt = slidingExpiry.isBefore(absoluteCeiling) ? slidingExpiry : absoluteCeiling;

        // the new token belongs to the SAME session — sessionStartedAt carries
        // forward unchanged, which is what makes the ceiling check above work
        return issue(oldToken.getUser(), oldToken.getSessionStartedAt(), expiresAt);
    }

    private AuthResponse issue(User user, LocalDateTime sessionStartedAt, LocalDateTime expiresAt) {
        String accessToken = jwtService.generateAccessToken(user.getEmail(), user.getId(), user.getRole().name());
        String refreshToken = jwtService.generateRefreshToken(user.getEmail(), user.getId());

        RefreshToken entity = RefreshToken.builder()
                .user(user)
                .tokenHash(hashUtil.sha256(refreshToken))
                .sessionStartedAt(sessionStartedAt)
                .expiresAt(expiresAt)
                .revoked(false)
                .build();
        refreshTokenRepository.save(entity);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getAccessTokenExpiryMs())
                .user(UserResponse.fromEntity(user))
                .build();
    }
}
