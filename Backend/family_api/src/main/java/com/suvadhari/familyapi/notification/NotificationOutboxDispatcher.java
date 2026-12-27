package com.suvadhari.familyapi.notification;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.config.AppProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Delivers the notification outbox to notification_api, oldest first. A failed delivery is retried
 * with exponential backoff (5 s, 10 s, 20 s … at most 1 hour apart); later entries wait behind it, so
 * a "resolve" never overtakes the notification it resolves. Rows are locked while they are delivered,
 * so several instances of family_api can run the job safely.
 */
@Component
public class NotificationOutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationOutboxDispatcher.class);
    private static final int BATCH = 50;
    private static final Duration FIRST_RETRY = Duration.ofSeconds(5);
    private static final Duration MAX_RETRY = Duration.ofHours(1);
    private static final Duration KEEP_SENT = Duration.ofDays(7);

    private final JdbcTemplate jdbc;
    private final NotificationSender sender;
    private final Clock clock;
    private final int maxAttempts;

    public NotificationOutboxDispatcher(JdbcTemplate jdbc, NotificationSender sender, Clock clock, AppProperties properties) {
        this.jdbc = jdbc;
        this.sender = sender;
        this.clock = clock;
        this.maxAttempts = properties.notificationApi().maxAttempts();
    }

    private record Entry(UUID id, String kind, String payload, int attempts, Instant nextAttemptAt) {
    }

    /** Delivers what is due, in order, stopping at the first failure. Returns how many were delivered. */
    @Transactional
    public int dispatchDue() {
        Instant now = clock.instant();
        // Plain FOR UPDATE (not SKIP LOCKED): a second instance waits for the first, then re-checks the rows,
        // so entries are never delivered twice or out of order.
        List<Entry> pending = jdbc.query("""
                SELECT id, kind, payload::text AS payload, attempts, next_attempt_at FROM notification_outbox
                 WHERE status = 'PENDING' ORDER BY seq LIMIT ? FOR UPDATE
                """, (rs, i) -> new Entry(rs.getObject("id", UUID.class), rs.getString("kind"), rs.getString("payload"),
                rs.getInt("attempts"), rs.getTimestamp("next_attempt_at").toInstant()), BATCH);
        int delivered = 0;
        for (Entry entry : pending) {
            if (entry.nextAttemptAt().isAfter(now)) {
                break; // the oldest pending entry is waiting for its retry: keep the order
            }
            try {
                sender.send(entry.kind(), entry.payload());
                jdbc.update("UPDATE notification_outbox SET status = 'SENT', sent_at = ?, attempts = attempts + 1, last_error = NULL WHERE id = ?",
                        Timestamp.from(clock.instant()), entry.id());
                delivered++;
            } catch (NotificationSender.PermanentFailure e) {
                log.error("Notification {} was rejected and will not be retried: {}", entry.id(), e.getMessage());
                markFailed(entry, e);
            } catch (RuntimeException e) {
                int attempts = entry.attempts() + 1;
                if (attempts >= maxAttempts) {
                    log.error("Giving up on notification {} after {} attempts: {}", entry.id(), attempts, e.getMessage());
                    markFailed(entry, e);
                    continue;
                }
                Instant retryAt = clock.instant().plus(backoff(attempts));
                jdbc.update("UPDATE notification_outbox SET attempts = ?, next_attempt_at = ?, last_error = ? WHERE id = ?",
                        attempts, Timestamp.from(retryAt), truncate(e.toString()), entry.id());
                log.warn("Could not deliver notification {} (attempt {}), retrying at {}: {}", entry.id(), attempts, retryAt,
                        e.getMessage());
                break;
            }
        }
        return delivered;
    }

    /** Forgets delivered entries after a week. */
    @Transactional
    public int purgeSent() {
        return jdbc.update("DELETE FROM notification_outbox WHERE status = 'SENT' AND sent_at < ?",
                Timestamp.from(clock.instant().minus(KEEP_SENT)));
    }

    private void markFailed(Entry entry, RuntimeException e) {
        jdbc.update("UPDATE notification_outbox SET status = 'FAILED', attempts = attempts + 1, last_error = ? WHERE id = ?",
                truncate(e.toString()), entry.id());
    }

    static Duration backoff(int attempts) {
        Duration delay = FIRST_RETRY.multipliedBy(1L << Math.min(attempts - 1, 20));
        return delay.compareTo(MAX_RETRY) > 0 ? MAX_RETRY : delay;
    }

    private static String truncate(String s) {
        return s.length() <= 500 ? s : s.substring(0, 500);
    }
}
