package com.localservicesfinder.auth.service;

import com.localservicesfinder.auth.entity.PasswordResetToken;
import com.localservicesfinder.auth.entity.User;
import com.localservicesfinder.auth.repository.PasswordResetTokenRepository;
import com.localservicesfinder.auth.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {

    public static final Duration TOKEN_TTL = Duration.ofMinutes(30);
    private static final int TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetRateLimiter rateLimiter;
    private final PasswordResetEmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private Clock clock = Clock.systemUTC();

    public PasswordResetService(
        UserRepository userRepository,
        PasswordResetTokenRepository tokenRepository,
        PasswordResetRateLimiter rateLimiter,
        PasswordResetEmailService emailService,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.rateLimiter = rateLimiter;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    void setClock(Clock clock) {
        this.clock = clock;
    }

    @Transactional
    public RequestResetResult requestPasswordReset(String rawEmail, String clientIp, String baseUrl, Locale locale) {
        String normalizedEmail = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        if (!rateLimiter.tryConsume(normalizedEmail, clientIp)) {
            return RequestResetResult.RATE_LIMITED;
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || user.isBlocked()) {
            return RequestResetResult.ACCEPTED;
        }

        Instant now = clock.instant();
        tokenRepository.markAllUnusedAsUsed(user.getId(), now);

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(sha256Hex(rawToken));
        token.setExpiresAt(now.plus(TOKEN_TTL));
        tokenRepository.save(token);

        String resetUrl = baseUrl + "/reset-password?token=" + rawToken;
        Locale mailLocale = "hi".equals(user.getLanguage()) ? Locale.forLanguageTag("hi") : locale;
        emailService.sendResetEmail(user.getEmail(), resetUrl, mailLocale);
        return RequestResetResult.ACCEPTED;
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        PasswordResetToken token = tokenRepository.findWithUserByTokenHash(sha256Hex(rawToken.trim())).orElse(null);
        return isUsable(token, clock.instant());
    }

    @Transactional
    public boolean resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        Instant now = clock.instant();
        PasswordResetToken token = tokenRepository.findWithUserByTokenHash(sha256Hex(rawToken.trim())).orElse(null);
        if (!isUsable(token, now)) {
            return false;
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.setUsedAt(now);
        tokenRepository.save(token);
        tokenRepository.markAllUnusedAsUsed(user.getId(), now);
        return true;
    }

    private boolean isUsable(PasswordResetToken token, Instant now) {
        return token != null
            && token.getUsedAt() == null
            && token.getExpiresAt().isAfter(now)
            && !token.getUser().isBlocked();
    }

    public static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public enum RequestResetResult {
        ACCEPTED,
        RATE_LIMITED
    }
}
