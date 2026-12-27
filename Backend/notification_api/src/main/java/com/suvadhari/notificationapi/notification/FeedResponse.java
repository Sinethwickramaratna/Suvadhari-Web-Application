package com.suvadhari.notificationapi.notification;

import java.util.List;

/** One page of the feed. {@code nextCursor}: pass as {@code before} for the next page (null = no more). */
public record FeedResponse(List<NotificationResponse> items, long unreadCount, String nextCursor) {
}
