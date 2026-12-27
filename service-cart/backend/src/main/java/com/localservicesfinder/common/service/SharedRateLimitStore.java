package com.localservicesfinder.common.service;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

/** A database-backed limiter shared by all app instances. Subjects are stored only as SHA-256 digests. */
@Component
public class SharedRateLimitStore {

    private final JdbcTemplate jdbc;

    public SharedRateLimitStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public boolean tryConsume(String scope, String subject, int limit, Duration window, Instant now) {
        if (subject == null || subject.isBlank() || limit < 1 || window.isNegative() || window.isZero()) return false;
        String hash = hash(scope, subject);
        lockKey(scope, hash, now);
        Instant cutoff = now.minus(window);
        jdbc.update("delete from rate_limit_events where scope = ? and subject_hash = ? and occurred_at <= ?",
            scope, hash, Timestamp.from(cutoff));
        Long used = jdbc.queryForObject(
            "select count(*) from rate_limit_events where scope = ? and subject_hash = ? and occurred_at > ?",
            Long.class, scope, hash, Timestamp.from(cutoff));
        if (used != null && used >= limit) return false;
        jdbc.update("insert into rate_limit_events(scope, subject_hash, occurred_at) values (?, ?, ?)",
            scope, hash, Timestamp.from(now));
        jdbc.update("update rate_limit_keys set updated_at = ? where scope = ? and subject_hash = ?",
            Timestamp.from(now), scope, hash);
        return true;
    }

    @Transactional(readOnly = true)
    public boolean isLocked(String scope, String subject, Instant now) {
        if (subject == null || subject.isBlank()) return false;
        List<Instant> locks = jdbc.query(
            "select locked_until from rate_limit_keys where scope = ? and subject_hash = ?",
            (rs, row) -> {
                Timestamp value = rs.getTimestamp(1);
                return value == null ? null : value.toInstant();
            }, scope, hash(scope, subject));
        return !locks.isEmpty() && locks.getFirst() != null && now.isBefore(locks.getFirst());
    }

    @Transactional
    public void recordFailure(String scope, String subject, int maxFailures, Duration lockDuration, Instant now) {
        if (subject == null || subject.isBlank()) return;
        String hash = hash(scope, subject);
        lockKey(scope, hash, now);
        List<LoginState> states = jdbc.query(
            "select failed_count, locked_until from rate_limit_keys where scope = ? and subject_hash = ? for update",
            (rs, row) -> {
                Timestamp locked = rs.getTimestamp("locked_until");
                return new LoginState(rs.getInt("failed_count"), locked == null ? null : locked.toInstant());
            }, scope, hash);
        LoginState state = states.getFirst();
        int nextCount = state.lockedUntil() != null && !now.isBefore(state.lockedUntil())
            ? 1 : state.failedCount() + 1;
        Instant lockedUntil = nextCount >= maxFailures ? now.plus(lockDuration) : null;
        jdbc.update("update rate_limit_keys set failed_count = ?, locked_until = ?, updated_at = ? where scope = ? and subject_hash = ?",
            nextCount, lockedUntil == null ? null : Timestamp.from(lockedUntil), Timestamp.from(now), scope, hash);
    }

    @Transactional
    public void resetFailures(String scope, String subject) {
        if (subject == null || subject.isBlank()) return;
        jdbc.update("delete from rate_limit_keys where scope = ? and subject_hash = ?", scope, hash(scope, subject));
    }

    @Transactional
    public void clearScopes(String... scopes) {
        for (String scope : scopes) {
            jdbc.update("delete from rate_limit_events where scope = ?", scope);
            jdbc.update("delete from rate_limit_keys where scope = ?", scope);
        }
    }

    @Scheduled(fixedDelay = 3_600_000L)
    @Transactional
    public void removeExpiredEntries() {
        Instant eventsBefore = Instant.now().minus(Duration.ofDays(2));
        Instant keysBefore = Instant.now().minus(Duration.ofDays(30));
        jdbc.update("delete from rate_limit_events where occurred_at < ?", Timestamp.from(eventsBefore));
        jdbc.update("delete from rate_limit_keys where updated_at < ?", Timestamp.from(keysBefore));
    }

    private void lockKey(String scope, String hash, Instant now) {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            var savepoint = connection.setSavepoint();
            try (PreparedStatement insert = connection.prepareStatement(
                "insert into rate_limit_keys(scope, subject_hash, failed_count, locked_until, updated_at) values (?, ?, 0, null, ?)")) {
                insert.setString(1, scope);
                insert.setString(2, hash);
                insert.setTimestamp(3, Timestamp.from(now));
                insert.executeUpdate();
            } catch (SQLException exception) {
                if (!"23505".equals(exception.getSQLState())) throw exception;
                connection.rollback(savepoint);
            } finally {
                try { connection.releaseSavepoint(savepoint); } catch (SQLException ignored) { }
            }
            return null;
        });
        jdbc.queryForObject("select failed_count from rate_limit_keys where scope = ? and subject_hash = ? for update",
            Integer.class, scope, hash);
    }

    private String hash(String scope, String subject) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(scope.getBytes(StandardCharsets.UTF_8));
            digest.update((byte) ':');
            digest.update(subject.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private record LoginState(int failedCount, Instant lockedUntil) { }
}
