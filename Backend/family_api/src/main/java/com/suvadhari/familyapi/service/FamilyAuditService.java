package com.suvadhari.familyapi.service;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

/**
 * Append-only security audit trail (family_audit_events). Written in the same transaction as the
 * change it describes, so a change is never committed without its audit row. Details hold ids and
 * relationship types only, never names or other personal details.
 */
@Service
public class FamilyAuditService {

    private static final Logger log = LoggerFactory.getLogger(FamilyAuditService.class);

    public enum Action {
        GROUP_CREATED, GROUP_UPDATED, GROUP_ARCHIVED, GROUP_DELETED,
        MEMBER_ADDED, MEMBER_UPDATED, MEMBER_ACCESS_CHANGED, MEMBER_REMOVED, MEMBER_LEFT, MEMBER_LINKED,
        RELATIONSHIP_ADDED, RELATIONSHIP_REMOVED,
        INVITATION_SENT, INVITATION_ACCEPTED, INVITATION_REJECTED, INVITATION_CANCELLED, INVITATION_EXPIRED
    }

    public enum Target {
        GROUP, MEMBER, RELATIONSHIP, INVITATION
    }

    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final Clock clock;

    public FamilyAuditService(JdbcTemplate jdbc, JsonMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    /** Builds a details map from key / value pairs, skipping null values. */
    public static Map<String, Object> details(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
            if (keysAndValues[i + 1] != null) {
                map.put(String.valueOf(keysAndValues[i]), String.valueOf(keysAndValues[i + 1]));
            }
        }
        return map;
    }

    /** @param actorUserId null when the system acted (e.g. invitation expiry) */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(UUID familyGroupId, UUID actorUserId, Action action, Target target, UUID targetId,
                       Map<String, ?> details) {
        jdbc.update("""
                        INSERT INTO family_audit_events
                            (id, family_group_id, actor_user_id, action, target_type, target_id, details, occurred_at)
                        VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
                        """,
                UUID.randomUUID(), familyGroupId, actorUserId, action.name(), target.name(), targetId,
                json.writeValueAsString(details == null ? Map.of() : details), Timestamp.from(clock.instant()));
        log.info("Audit {} {} {} in group {} by {}", action, target, targetId, familyGroupId, actorUserId);
    }
}
