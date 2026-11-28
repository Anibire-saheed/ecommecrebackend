package com.ethica.marketplace.config;

import com.ethica.marketplace.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtil {

    private SecurityUtil() {}

    public static Long currentUserId() {
        return currentPrincipal().getId();
    }

    public static String currentUserEmail() {
        return currentPrincipal().getUsername();
    }

    public static UserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("No authenticated user in context");
        }
        return principal;
    }
}
