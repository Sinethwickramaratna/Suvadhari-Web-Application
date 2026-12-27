package com.suvadhari.familyapi.notification;

/** Delivers one outbox entry to notification_api. Throws if it was not delivered. */
public interface NotificationSender {

    /** @param kind NOTIFY or RESOLVE; @param payloadJson the request body */
    void send(String kind, String payloadJson);

    /** Thrown when retrying cannot help (the request itself was rejected as invalid). */
    class PermanentFailure extends RuntimeException {
        public PermanentFailure(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
