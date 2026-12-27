package com.suvadhari.familyapi.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import com.suvadhari.familyapi.notification.NotificationSender;

import tools.jackson.databind.json.JsonMapper;

/** Stands in for notification_api: records what is delivered, and can be told to fail. */
public class RecordingNotificationSender implements NotificationSender {

    public record Delivery(String kind, Map<String, Object> payload) {
        public Object get(String field) {
            return payload.get(field);
        }
    }

    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Delivery> delivered = new CopyOnWriteArrayList<>();
    private volatile Function<Delivery, RuntimeException> failure = d -> null;

    @Override
    @SuppressWarnings("unchecked")
    public void send(String kind, String payloadJson) {
        Delivery delivery = new Delivery(kind, json.readValue(payloadJson, Map.class));
        RuntimeException error = failure.apply(delivery);
        if (error != null) {
            throw error;
        }
        delivered.add(delivery);
    }

    public List<Delivery> delivered() {
        return new ArrayList<>(delivered);
    }

    /** Return an exception to fail that delivery, or null to accept it. */
    public void failWhen(Function<Delivery, RuntimeException> failure) {
        this.failure = failure;
    }

    public void reset() {
        delivered.clear();
        failure = d -> null;
    }
}
