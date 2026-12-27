package com.localservicesfinder.auth.service;

import com.localservicesfinder.common.service.SharedRateLimitStore;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/** Five failed attempts lock an email and source IP for ten minutes, shared across app instances. */
@Component
public class LoginRateLimiter {

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(10);

    private final SharedRateLimitStore store;
    private Clock clock = Clock.systemUTC();

    public LoginRateLimiter(SharedRateLimitStore store) {
        this.store = store;
    }

    void setClock(Clock clock) {
        this.clock = clock;
    }

    public void clearAll() {
        store.clearScopes("login-email", "login-ip");
    }

    public boolean isLocked(String email, String ip) {
        return store.isLocked("login-email", normalizeEmail(email), clock.instant())
            || store.isLocked("login-ip", normalizeIp(ip), clock.instant());
    }

    public void recordFailure(String email, String ip) {
        store.recordFailure("login-email", normalizeEmail(email), MAX_ATTEMPTS, LOCK_DURATION, clock.instant());
        store.recordFailure("login-ip", normalizeIp(ip), MAX_ATTEMPTS, LOCK_DURATION, clock.instant());
    }

    public void reset(String email, String ip) {
        store.resetFailures("login-email", normalizeEmail(email));
        store.resetFailures("login-ip", normalizeIp(ip));
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase();
    }

    private String normalizeIp(String ip) {
        return ip == null || ip.isBlank() ? null : ip.trim();
    }
}
