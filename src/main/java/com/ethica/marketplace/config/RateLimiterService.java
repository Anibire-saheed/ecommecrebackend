package com.ethica.marketplace.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

// Deliberate gap this closes: before this, nothing stopped repeated failed
// logins or repeated OTP-request spam — /api/auth/login had no lockout, and
// /api/auth/resend-otp, /api/auth/forgot-password, and /api/auth/signup had
// no throttling at all (an attacker or a buggy frontend retry loop could
// email-bomb an address, or brute-force a password, indefinitely).
//
// Three independent counters, each with its own window:
//  - "login" (per email) — 5 failed attempts locks that account out for 15
//    minutes. Catches brute force against ONE account. Cleared immediately
//    on a successful login (see AuthServiceImpl).
//  - "login IP" (per source IP) — 20 failed attempts across ANY accounts
//    locks that IP out for 15 minutes. This is the one that actually matters
//    for CREDENTIAL STUFFING specifically: that attack's whole pattern is
//    many different accounts, few attempts each, from one source — which
//    the per-email counter alone would never catch (each account only sees
//    1-2 failures, well under its own threshold). Deliberately NOT cleared
//    on a successful login, since a stuffing run can include real hits mixed
//    in with failures and the IP is still worth flagging regardless.
//  - "otp" (per email) — 3 OTP-triggering requests per 10 minutes (covers
//    signup, resend-otp, and forgot-password, since all three send an email).
//
// This is in-memory (Caffeine) and per-JVM — fine for one app instance. If
// you run multiple instances behind a load balancer, an attacker could get
// the full allowance PER INSTANCE rather than in total; move this to Redis
// (or a shared counter) if that matters for your deployment. The IP address
// itself is only as trustworthy as whatever sits in front of this app —
// see AuthController for how it's extracted and why that matters behind a
// reverse proxy/load balancer.
@Component
public class RateLimiterService {

    @Autowired(required = false)
    private StringRedisTemplate redis;

    private volatile boolean redisAvailable = true;

    private final Cache<String, AtomicInteger> loginAttempts = Caffeine.newBuilder()
            .expireAfterWrite(15, TimeUnit.MINUTES)
            .maximumSize(100_000)
            .build();

    private final Cache<String, AtomicInteger> loginAttemptsByIp = Caffeine.newBuilder()
            .expireAfterWrite(15, TimeUnit.MINUTES)
            .maximumSize(100_000)
            .build();

    private final Cache<String, AtomicInteger> otpRequests = Caffeine.newBuilder()
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .maximumSize(100_000)
            .build();

    private final Cache<String, AtomicInteger> passwordResetAttemptsByIp = Caffeine.newBuilder()
            .expireAfterWrite(15, TimeUnit.MINUTES)
            .maximumSize(100_000)
            .build();

    private final Cache<String, AtomicInteger> contactMessagesByIp = Caffeine.newBuilder()
            .expireAfterWrite(1, TimeUnit.HOURS)
            .maximumSize(100_000)
            .build();

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int MAX_LOGIN_ATTEMPTS_PER_IP = 20;
    private static final int MAX_OTP_REQUESTS = 3;
    private static final int MAX_PASSWORD_RESET_ATTEMPTS_PER_IP = 10;
    private static final int MAX_CONTACT_MESSAGES_PER_IP = 10;

    public boolean isLoginLocked(String email) {
        String normalizedEmail = email.toLowerCase();
        return withRedis(
                () -> current("rate:login:" + normalizedEmail) >= MAX_LOGIN_ATTEMPTS,
                () -> countAtLeast(loginAttempts, normalizedEmail, MAX_LOGIN_ATTEMPTS));
    }

    public void recordLoginFailure(String email) {
        String normalizedEmail = email.toLowerCase();
        withRedis(() -> increment("rate:login:" + normalizedEmail, 15), () -> {
            loginAttempts.get(normalizedEmail, k -> new AtomicInteger(0)).incrementAndGet();
            return null;
        });
    }

    public void clearLoginAttempts(String email) {
        String normalizedEmail = email.toLowerCase();
        withRedis(() -> redis.delete("rate:login:" + normalizedEmail), () -> {
            loginAttempts.invalidate(normalizedEmail);
            return null;
        });
    }

    public boolean isIpLocked(String ip) {
        return withRedis(
                () -> current("rate:login-ip:" + ip) >= MAX_LOGIN_ATTEMPTS_PER_IP,
                () -> countAtLeast(loginAttemptsByIp, ip, MAX_LOGIN_ATTEMPTS_PER_IP));
    }

    public void recordLoginFailureForIp(String ip) {
        withRedis(() -> increment("rate:login-ip:" + ip, 15), () -> {
            loginAttemptsByIp.get(ip, k -> new AtomicInteger(0)).incrementAndGet();
            return null;
        });
    }

    // returns true if this request is allowed (and counts it), false if the
    // limit for this window has already been reached
    public boolean tryConsumeOtpRequest(String email) {
        String normalizedEmail = email.toLowerCase();
        return withRedis(
                () -> increment("rate:otp:" + normalizedEmail, 10) <= MAX_OTP_REQUESTS,
                () -> otpRequests.get(normalizedEmail, k -> new AtomicInteger(0)).incrementAndGet()
                        <= MAX_OTP_REQUESTS);
    }

    public boolean tryConsumePasswordResetAttempt(String ip) {
        return withRedis(
                () -> increment("rate:password-reset-ip:" + ip, 15) <= MAX_PASSWORD_RESET_ATTEMPTS_PER_IP,
                () -> passwordResetAttemptsByIp.get(ip, k -> new AtomicInteger(0)).incrementAndGet()
                        <= MAX_PASSWORD_RESET_ATTEMPTS_PER_IP);
    }

    public boolean tryConsumeContactMessage(String ip) {
        return contactMessagesByIp.get(ip, key -> new AtomicInteger(0)).incrementAndGet()
                <= MAX_CONTACT_MESSAGES_PER_IP;
    }

    private <T> T withRedis(Supplier<T> redisOperation, Supplier<T> fallbackOperation) {
        if (redis == null || !redisAvailable) return fallbackOperation.get();
        try {
            return redisOperation.get();
        } catch (DataAccessException ex) {
            redisAvailable = false;
            return fallbackOperation.get();
        }
    }

    private boolean countAtLeast(Cache<String, AtomicInteger> cache, String key, int threshold) {
        AtomicInteger count = cache.getIfPresent(key);
        return count != null && count.get() >= threshold;
    }

    private long current(String key) {
        String value = redis.opsForValue().get(key);
        return value == null ? 0 : Long.parseLong(value);
    }

    private long increment(String key, long ttlMinutes) {
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) redis.expire(key, ttlMinutes, TimeUnit.MINUTES);
        return count == null ? 0 : count;
    }
}
