package com.suvadhari.notificationapi.notification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /** A page of the feed, newest first; (beforeCreatedAt, beforeId) is the cursor (null = from the top). */
    @Query(value = """
            select * from notifications
             where recipient_user_id = :userId and dismissed_at is null
               and (cast(:beforeCreatedAt as timestamptz) is null
                    or (created_at, id) < (cast(:beforeCreatedAt as timestamptz), cast(:beforeId as uuid)))
               and (:unreadOnly = false or read_at is null)
             order by created_at desc, id desc
             limit :limit
            """, nativeQuery = true)
    List<Notification> feed(@Param("userId") UUID userId, @Param("beforeCreatedAt") Instant beforeCreatedAt,
                            @Param("beforeId") UUID beforeId, @Param("unreadOnly") boolean unreadOnly,
                            @Param("limit") int limit);

    @Query("select count(n) from Notification n where n.recipientUserId = :userId and n.readAt is null and n.dismissedAt is null")
    long countUnread(@Param("userId") UUID userId);

    Optional<Notification> findByIdAndRecipientUserIdAndDismissedAtIsNull(UUID id, UUID recipientUserId);

    Optional<Notification> findBySourceAndDedupeKey(String source, String dedupeKey);

    @Modifying
    @Query("update Notification n set n.readAt = :at where n.recipientUserId = :userId and n.readAt is null and n.dismissedAt is null")
    int markAllRead(@Param("userId") UUID userId, @Param("at") Instant at);

    @Modifying
    @Query("""
            update Notification n set n.dismissedAt = :at, n.readAt = coalesce(n.readAt, :at)
             where n.recipientUserId = :userId and n.dismissedAt is null
            """)
    int dismissAll(@Param("userId") UUID userId, @Param("at") Instant at);

    /** The thing these notifications asked about was dealt with: no more action, no longer unread. */
    @Modifying
    @Query("""
            update Notification n set n.resolvedAt = coalesce(n.resolvedAt, :at), n.readAt = coalesce(n.readAt, :at)
             where n.source = :source and n.referenceType = :referenceType and n.referenceId = :referenceId
               and n.resolvedAt is null
            """)
    int resolve(@Param("source") String source, @Param("referenceType") String referenceType,
                @Param("referenceId") String referenceId, @Param("at") Instant at);

    /** Inserts unless (source, dedupe_key) already exists; returns 1 if inserted, 0 if it was a repeat. */
    @Modifying
    @Query(value = """
            insert into notifications (id, recipient_user_id, source, type, category, title, body, link,
                                       reference_type, reference_id, dedupe_key, created_at)
            values (:id, :recipient, :source, :type, :category, :title, :body, :link,
                    :referenceType, :referenceId, :dedupeKey, :createdAt)
            on conflict (source, dedupe_key) where dedupe_key is not null do nothing
            """, nativeQuery = true)
    int insertOnce(@Param("id") UUID id, @Param("recipient") UUID recipient, @Param("source") String source,
                   @Param("type") String type, @Param("category") String category, @Param("title") String title,
                   @Param("body") String body, @Param("link") String link, @Param("referenceType") String referenceType,
                   @Param("referenceId") String referenceId, @Param("dedupeKey") String dedupeKey,
                   @Param("createdAt") Instant createdAt);

    @Modifying
    @Query("delete from Notification n where n.createdAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
