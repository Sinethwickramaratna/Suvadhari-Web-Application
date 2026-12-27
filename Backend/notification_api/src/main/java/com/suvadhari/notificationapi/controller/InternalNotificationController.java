package com.suvadhari.notificationapi.controller;

import java.util.Map;

import com.suvadhari.notificationapi.notification.CreateNotificationRequest;
import com.suvadhari.notificationapi.notification.NotificationService;
import com.suvadhari.notificationapi.notification.ResolveRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * For the other Suvadhari services only ({@code X-Internal-Api-Key}); never routed by the gateway.
 *
 * <pre>
 * POST /internal/notifications           create one   -> 201 {id}, or 200 {id} for a repeat (same source + dedupeKey)
 * POST /internal/notifications/resolve   {source, referenceType, referenceId} -> {resolved}
 * </pre>
 */
@RestController
@RequestMapping("/internal/notifications")
public class InternalNotificationController {

    private final NotificationService notifications;

    public InternalNotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CreateNotificationRequest request) {
        NotificationService.Created created = notifications.create(request);
        return ResponseEntity.status(created.isNew() ? HttpStatus.CREATED : HttpStatus.OK).body(Map.of("id", created.id()));
    }

    @PostMapping("/resolve")
    public Map<String, Integer> resolve(@Valid @RequestBody ResolveRequest request) {
        return Map.of("resolved", notifications.resolve(request));
    }
}
