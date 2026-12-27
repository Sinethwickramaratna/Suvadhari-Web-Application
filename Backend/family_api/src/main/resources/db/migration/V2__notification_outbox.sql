-- Transactional outbox for notifications to users (delivered to notification_api).
-- A row is written in the same transaction as the change it reports (e.g. an invitation being
-- accepted), so a notification is never lost or sent for a change that was rolled back.
-- NotificationOutboxDispatcher delivers rows in order and retries with backoff.

CREATE TABLE notification_outbox (
    id              UUID          PRIMARY KEY,
    seq             BIGINT        GENERATED ALWAYS AS IDENTITY,   -- delivery order (exact, even within one instant)
    kind            VARCHAR(20)   NOT NULL,     -- NOTIFY (create a notification) or RESOLVE (mark them done)
    payload         JSONB         NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    attempts        INT           NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    last_error      VARCHAR(500),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    sent_at         TIMESTAMPTZ,

    CONSTRAINT ck_notification_outbox_kind   CHECK (kind IN ('NOTIFY', 'RESOLVE')),
    CONSTRAINT ck_notification_outbox_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX ix_notification_outbox_due ON notification_outbox (seq) WHERE status = 'PENDING';
CREATE INDEX ix_notification_outbox_sent ON notification_outbox (sent_at) WHERE status = 'SENT';
