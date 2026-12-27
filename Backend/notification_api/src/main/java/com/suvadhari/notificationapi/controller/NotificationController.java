package com.suvadhari.notificationapi.controller;

import java.util.Map;
import java.util.UUID;

import com.suvadhari.notificationapi.notification.FeedResponse;
import com.suvadhari.notificationapi.notification.NotificationResponse;
import com.suvadhari.notificationapi.notification.NotificationService;
import com.suvadhari.notificationapi.security.CurrentUser;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in user's own notifications (any role).
 *
 * <pre>
 * GET    /api/notifications?limit=20&amp;before=&lt;cursor&gt;&amp;unreadOnly=false   {items, unreadCount, nextCursor}
 * GET    /api/notifications/unread-count                                  {count}
 * POST   /api/notifications/{id}/read
 * POST   /api/notifications/read-all                                      {updated}
 * DELETE /api/notifications/{id}                                          remove from the feed
 * POST   /api/notifications/clear                                         remove all from the feed
 * </pre>
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public FeedResponse feed(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer limit,
                             @RequestParam(required = false) String before,
                             @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return notifications.feed(CurrentUser.from(jwt).userId(), limit, before, unreadOnly);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", notifications.unreadCount(CurrentUser.from(jwt).userId()));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse read(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return notifications.markRead(CurrentUser.from(jwt).userId(), id);
    }

    @PostMapping("/read-all")
    public Map<String, Integer> readAll(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("updated", notifications.markAllRead(CurrentUser.from(jwt).userId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> dismiss(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        notifications.dismiss(CurrentUser.from(jwt).userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/clear")
    public Map<String, Integer> clear(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("removed", notifications.dismissAll(CurrentUser.from(jwt).userId()));
    }
}
