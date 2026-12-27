package com.suvadhari.notificationapi.notification;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Sent by another service to notify one user. Keep {@code title} and {@code body} free of clinical
 * details: they are shown in the top bar and on the dashboard.
 */
public record CreateNotificationRequest(
        @NotBlank @Size(max = 40) @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "source must be a service name like family_api")
        String source,
        @NotNull UUID recipientUserId,
        @NotBlank @Size(max = 60) @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "type must look like FAMILY_INVITATION_RECEIVED")
        String type,
        @NotNull NotificationCategory category,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 1000) String body,
        @Size(max = 300) @Pattern(regexp = "^/(?![/\\\\]).*$", message = "link must be an in-app path such as /family-members")
        String link,
        @Size(max = 60) @Pattern(regexp = "^[A-Z][A-Z0-9_]*$") String referenceType,
        @Size(max = 100) String referenceId,
        @Size(max = 200) String dedupeKey) {
}
