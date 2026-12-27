package com.localservicesfinder.auth.service;

import com.localservicesfinder.common.service.SharedRateLimitStore;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/** Allows at most three password reset requests per hour for each email and source IP. */
@Component
public class PasswordResetRateLimiter {

    public static final int MAX_REQUESTS_PER_HOUR = 3;
    public static final Duration WINDOW = Duration.ofHours(1);

    private final SharedRateLimitStore store;
    private Clock clock = Clock.systemUTC();

    public PasswordResetRateLimiter(SharedRateLimitStore store) {
        this.store = store;
    }

    void setClock(Clock clock) {
        this.clock = clock;
    }

    public void clearAll() {
        store.clearScopes("password-reset-email", "password-reset-ip");
    }

    public boolean tryConsume(String email, String ip) {
        return store.tryConsume("password-reset-email", normalizeEmail(email), MAX_REQUESTS_PER_HOUR, WINDOW, clock.instant())
            && store.tryConsume("password-reset-ip", normalizeIp(ip), MAX_REQUESTS_PER_HOUR, WINDOW, clock.instant());
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase();
    }

    private String normalizeIp(String ip) {
        return ip == null || ip.isBlank() ? null : ip.trim();
    }
}
