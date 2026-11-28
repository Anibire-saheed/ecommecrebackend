package com.ethica.marketplace.util;

import jakarta.servlet.http.HttpServletRequest;

// Used by RateLimiterService's IP-based login lockout (credential-stuffing
// defense) — see AuthController.
//
// IMPORTANT CAVEAT: X-Forwarded-For is only trustworthy when this app sits
// behind a reverse proxy/load balancer that sets it itself and strips any
// client-supplied value first (Railway, Render, most managed platforms, and
// a correctly configured nginx/ALB all do this). If this app is ever
// internet-facing directly with no such proxy in front of it, a client can
// put ANYTHING in that header — including someone else's real IP, to frame
// them for a lockout, or a constantly-changing fake one to defeat the
// rate limiter entirely. Don't trust this value for anything more
// consequential than the best-effort rate limiting it's used for here; it is
// not an authentication or audit-trail signal.
public final class ClientIpUtil {

    private ClientIpUtil() {}

    public static String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            // leftmost entry is the original client when the proxy chain
            // appends rather than overwrites (the normal convention)
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
