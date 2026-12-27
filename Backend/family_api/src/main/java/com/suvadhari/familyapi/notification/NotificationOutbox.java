package com.suvadhari.familyapi.notification;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

/**
 * Queues notifications in the caller's transaction (transactional outbox): they are delivered only if
 * the change commits, and are not lost if notification_api is down at that moment.
 */
@Component
public class NotificationOutbox {

    static final String NOTIFY = "NOTIFY";
    static final String RESOLVE = "RESOLVE";

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final Clock clock;

    public NotificationOutbox(JdbcTemplate jdbc, JsonMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notify(FamilyNotification n) {
        UUID id = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("source", FamilyNotification.SOURCE);
        payload.put("recipientUserId", n.recipientUserId());
        payload.put("type", n.type());
        payload.put("category", FamilyNotification.CATEGORY);
        payload.put("title", n.title());
        payload.put("body", n.body());
        payload.put("link", n.link());
        payload.put("referenceType", n.referenceType());
        payload.put("referenceId", n.referenceId());
        payload.put("dedupeKey", id.toString()); // a retried delivery is a no-op at notification_api
        insert(id, NOTIFY, payload);
    }

    /** Marks the notifications about this thing as dealt with (e.g. the invitation was answered). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void resolve(String referenceType, String referenceId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("source", FamilyNotification.SOURCE);
        payload.put("referenceType", referenceType);
        payload.put("referenceId", referenceId);
        insert(UUID.randomUUID(), RESOLVE, payload);
    }

    private void insert(UUID id, String kind, Map<String, Object> payload) {
        Timestamp now = Timestamp.from(clock.instant());
        jdbc.update("""
                INSERT INTO notification_outbox (id, kind, payload, created_at, next_attempt_at)
                VALUES (?, ?, CAST(? AS jsonb), ?, ?)
                """, id, kind, json.writeValueAsString(payload), now, now);
    }
}
