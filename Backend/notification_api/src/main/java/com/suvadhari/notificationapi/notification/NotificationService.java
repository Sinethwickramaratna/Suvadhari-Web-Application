package com.suvadhari.notificationapi.notification;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import com.suvadhari.notificationapi.common.error.ApiException;
import com.suvadhari.notificationapi.common.util.Text;
import com.suvadhari.notificationapi.config.AppProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final Clock clock;
    private final AppProperties.Notifications settings;

    public NotificationService(NotificationRepository notifications, Clock clock, AppProperties properties) {
        this.notifications = notifications;
        this.clock = clock;
        this.settings = properties.notifications();
    }

    // --- the user's feed -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public FeedResponse feed(UUID userId, Integer limit, String before, boolean unreadOnly) {
        int size = limit == null ? settings.pageSize() : Math.max(1, Math.min(limit, settings.maxPageSize()));
        Cursor cursor = Cursor.parse(before);
        List<Notification> page = notifications.feed(userId, cursor == null ? null : cursor.createdAt(),
                cursor == null ? null : cursor.id(), unreadOnly, size + 1);
        boolean more = page.size() > size;
        List<Notification> items = more ? page.subList(0, size) : page;
        String next = more ? Cursor.of(items.get(items.size() - 1)) : null;
        return new FeedResponse(items.stream().map(NotificationResponse::from).toList(), notifications.countUnread(userId),
                next);
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notifications.countUnread(userId);
    }

    @Transactional
    public NotificationResponse markRead(UUID userId, UUID id) {
        Notification n = own(userId, id);
        n.markRead(clock.instant());
        return NotificationResponse.from(n);
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notifications.markAllRead(userId, clock.instant());
    }

    @Transactional
    public void dismiss(UUID userId, UUID id) {
        own(userId, id).dismiss(clock.instant());
    }

    @Transactional
    public int dismissAll(UUID userId) {
        return notifications.dismissAll(userId, clock.instant());
    }

    /** Someone else's notification does not exist, as far as the caller can tell. */
    private Notification own(UUID userId, UUID id) {
        return notifications.findByIdAndRecipientUserIdAndDismissedAtIsNull(id, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
    }

    // --- from other services ---------------------------------------------------------------------

    /** Creates the notification; a repeat with the same (source, dedupeKey) returns the existing one. */
    @Transactional
    public Created create(CreateNotificationRequest r) {
        String referenceId = Text.trimToNull(r.referenceId());
        if ((r.referenceType() == null) != (referenceId == null)) {
            throw ApiException.badRequest("referenceType and referenceId go together");
        }
        String dedupeKey = Text.trimToNull(r.dedupeKey());
        UUID id = UUID.randomUUID();
        int inserted = notifications.insertOnce(id, r.recipientUserId(), r.source(), r.type(), r.category().name(),
                r.title().strip(), Text.trimToNull(r.body()), Text.trimToNull(r.link()), r.referenceType(), referenceId,
                dedupeKey, clock.instant());
        if (inserted == 0) {
            // A retry of something already delivered (same source and dedupe key): nothing new.
            return new Created(notifications.findBySourceAndDedupeKey(r.source(), dedupeKey).orElseThrow().getId(), false);
        }
        log.info("Notification {} ({}) from {} for user {}", id, r.type(), r.source(), r.recipientUserId());
        return new Created(id, true);
    }

    @Transactional
    public int resolve(ResolveRequest r) {
        return notifications.resolve(r.source(), r.referenceType(), r.referenceId(), clock.instant());
    }

    @Transactional
    public int deleteOlderThanRetention() {
        return notifications.deleteOlderThan(clock.instant().minus(settings.retention()));
    }

    public record Created(UUID id, boolean isNew) {
    }

    /** Opaque paging cursor: base64url of "createdAt|id" of the last item of the previous page. */
    record Cursor(Instant createdAt, UUID id) {

        static String of(Notification n) {
            String raw = n.getCreatedAt().toString() + "|" + n.getId();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        }

        static Cursor parse(String value) {
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                String raw = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
                int bar = raw.indexOf('|');
                return new Cursor(Instant.parse(raw.substring(0, bar)), UUID.fromString(raw.substring(bar + 1)));
            } catch (RuntimeException e) {
                throw ApiException.badRequest("Invalid cursor");
            }
        }
    }
}
