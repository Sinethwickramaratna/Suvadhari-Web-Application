package com.suvadhari.notificationapi.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes notifications older than {@code app.notifications.retention}, once a day. */
@Component
class RetentionJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);

    private final NotificationService notifications;

    RetentionJob(NotificationService notifications) {
        this.notifications = notifications;
    }

    @Scheduled(fixedDelayString = "PT24H", initialDelayString = "PT10M")
    void run() {
        int deleted = notifications.deleteOlderThanRetention();
        if (deleted > 0) {
            log.info("Deleted {} notifications past the retention period", deleted);
        }
    }
}
