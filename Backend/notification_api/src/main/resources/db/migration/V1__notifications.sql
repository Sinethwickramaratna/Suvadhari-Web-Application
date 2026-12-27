-- notification_api: one feed per user. Rows are written by other services through
-- POST /internal/notifications and read by the user through /api/notifications.
-- recipient_user_id is a logical reference to admin_api's users (no cross-service foreign key).

CREATE TABLE notifications (
    id                UUID          PRIMARY KEY,
    recipient_user_id UUID          NOT NULL,
    source            VARCHAR(40)   NOT NULL,   -- sending service, e.g. family_api
    type              VARCHAR(60)   NOT NULL,   -- e.g. FAMILY_INVITATION_RECEIVED
    category          VARCHAR(30)   NOT NULL,   -- FAMILY, ACCESS, APPOINTMENT, RECORDS, PHARMACY, ACCOUNT, SYSTEM
    title             VARCHAR(200)  NOT NULL,
    body              VARCHAR(1000),
    link              VARCHAR(300),             -- client path to open, e.g. /family-members
    reference_type    VARCHAR(60),              -- what it is about, e.g. FAMILY_INVITATION
    reference_id      VARCHAR(100),
    dedupe_key        VARCHAR(200),             -- the sender's id for this notification (retries are no-ops)
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    read_at           TIMESTAMPTZ,
    resolved_at       TIMESTAMPTZ,              -- the thing it asked about was dealt with (e.g. invitation answered)
    dismissed_at      TIMESTAMPTZ,              -- removed from the feed by the user

    CONSTRAINT ck_notifications_type     CHECK (type ~ '^[A-Z][A-Z0-9_]*$'),
    CONSTRAINT ck_notifications_category CHECK (category ~ '^[A-Z][A-Z0-9_]*$'),
    -- only in-app paths: never an external URL (no open redirects from a notification)
    CONSTRAINT ck_notifications_link     CHECK (link IS NULL OR (link LIKE '/%' AND link NOT LIKE '//%' AND link NOT LIKE '/\%' ESCAPE '!')),
    CONSTRAINT ck_notifications_reference CHECK ((reference_type IS NULL) = (reference_id IS NULL))
);

CREATE UNIQUE INDEX ux_notifications_dedupe ON notifications (source, dedupe_key) WHERE dedupe_key IS NOT NULL;
CREATE INDEX ix_notifications_feed ON notifications (recipient_user_id, created_at DESC, id DESC) WHERE dismissed_at IS NULL;
CREATE INDEX ix_notifications_unread ON notifications (recipient_user_id) WHERE read_at IS NULL AND dismissed_at IS NULL;
CREATE INDEX ix_notifications_reference ON notifications (source, reference_type, reference_id) WHERE reference_id IS NOT NULL;
CREATE INDEX ix_notifications_created ON notifications (created_at);
