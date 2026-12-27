package com.suvadhari.notificationapi.notification;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One notification for one user. Created by another service; read, dismissed and resolved later. */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    private UUID id;

    @Column(name = "recipient_user_id", nullable = false)
    private UUID recipientUserId;

    @Column(nullable = false, length = 40)
    private String source;

    @Column(nullable = false, length = 60)
    private String type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationCategory category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String body;

    @Column(length = 300)
    private String link;

    @Column(name = "reference_type", length = 60)
    private String referenceType;

    @Column(name = "reference_id", length = 100)
    private String referenceId;

    @Column(name = "dedupe_key", length = 200)
    private String dedupeKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "dismissed_at")
    private Instant dismissedAt;

    protected Notification() {
    }

    public Notification(UUID id, UUID recipientUserId, String source, String type, NotificationCategory category,
                        String title, String body, String link, String referenceType, String referenceId,
                        String dedupeKey, Instant createdAt) {
        this.id = id;
        this.recipientUserId = recipientUserId;
        this.source = source;
        this.type = type;
        this.category = category;
        this.title = title;
        this.body = body;
        this.link = link;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.dedupeKey = dedupeKey;
        this.createdAt = createdAt;
    }

    public void markRead(Instant at) {
        if (readAt == null) {
            readAt = at;
        }
    }

    public void dismiss(Instant at) {
        markRead(at);
        if (dismissedAt == null) {
            dismissedAt = at;
        }
    }

    public UUID getId() { return id; }
    public UUID getRecipientUserId() { return recipientUserId; }
    public String getSource() { return source; }
    public String getType() { return type; }
    public NotificationCategory getCategory() { return category; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getLink() { return link; }
    public String getReferenceType() { return referenceType; }
    public String getReferenceId() { return referenceId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getDismissedAt() { return dismissedAt; }
}
