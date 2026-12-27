package com.suvadhari.familyapi.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the outbox delivery in the background. Disabled with app.notification-api.dispatch-enabled=false. */
@Component
@ConditionalOnProperty(prefix = "app.notification-api", name = "dispatch-enabled", havingValue = "true", matchIfMissing = true)
class NotificationOutboxJob {

    private final NotificationOutboxDispatcher dispatcher;

    NotificationOutboxJob(NotificationOutboxDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Scheduled(fixedDelayString = "${app.notification-api.dispatch-interval:PT3S}", initialDelayString = "PT10S")
    void deliver() {
        while (dispatcher.dispatchDue() == 50) {
            // a full batch was delivered: there may be more
        }
    }

    @Scheduled(fixedDelayString = "PT6H", initialDelayString = "PT15M")
    void purge() {
        dispatcher.purgeSent();
    }
}
