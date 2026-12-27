package com.suvadhari.notificationapi.notification;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NotificationResponse(
        UUID id,
        String type,
        NotificationCategory category,
        String title,
        String body,
        String link,
        String referenceType,
        String referenceId,
        String source,
        Instant createdAt,
        @JsonProperty("isRead") boolean read,
        @JsonProperty("isResolved") boolean resolved) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getCategory(), n.getTitle(), n.getBody(), n.getLink(),
                n.getReferenceType(), n.getReferenceId(), n.getSource(), n.getCreatedAt(), n.getReadAt() != null,
                n.getResolvedAt() != null);
    }
}
