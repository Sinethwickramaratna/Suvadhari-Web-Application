# notification_api

The **notification** microservice of Suvadhari (CHMS): one notification feed per user, for every kind
of notification. Other services create notifications through its internal API; users read them in the
top-bar bell and on the dashboard.

- Spring Boot 4 · Java 17 · PostgreSQL (schema `notification` in the shared `suvadhari` database) · Flyway
- Base package `com.suvadhari.notificationapi` · port **5002** (`NOTIFICATION_API_PORT`)
- Accepts the access tokens issued by [admin_api](../admin_api/) (same `JWT_SECRET`, issuer `suvadhari`), any role

## Run locally

1. `cp .env.example .env`. `JWT_SECRET` must equal admin_api's. Set `INTERNAL_API_KEY` to a random value
   and put the same value in family_api's `.env` as `NOTIFICATION_API_INTERNAL_API_KEY`.
2. `mvn spring-boot:run` (or `docker compose up --build notification-api` from `Web/`). Flyway creates the
   `notification` schema and its table on start-up.
3. Client: `VITE_NOTIFICATION_API_BASE_URL=http://localhost:5002/api` in `Client/.env`.

Tests: `mvn test` (embedded PostgreSQL, so no database or Docker is needed).

## API for users (`/api/notifications`, any signed-in role)

Every user sees and changes only their own notifications; anyone else's answer 404.

| Method & path | |
|---|---|
| `GET /api/notifications?limit=20&before=<cursor>&unreadOnly=false` | `{items, unreadCount, nextCursor}`, newest first. Pass `nextCursor` as `before` for the next page |
| `GET /api/notifications/unread-count` | `{count}` |
| `POST /api/notifications/{id}/read` · `POST /api/notifications/read-all` | Mark as read |
| `DELETE /api/notifications/{id}` · `POST /api/notifications/clear` | Remove from the feed (kept until the retention period ends) |

An item: `id, type, category, title, body, link, referenceType, referenceId, source, createdAt, isRead, isResolved`.

## API for services (`/internal/notifications`, `X-Internal-Api-Key` only)

User tokens are not accepted here, and the gateway must never route `/internal/**`.

| Method & path | |
|---|---|
| `POST /internal/notifications` | Create one: `source` (e.g. `family_api`), `recipientUserId`, `type` (e.g. `FAMILY_INVITATION_RECEIVED`), `category` (FAMILY, ACCESS, APPOINTMENT, RECORDS, PHARMACY, ACCOUNT, SYSTEM), `title`, `body`, `link`, `referenceType` + `referenceId` (optional), `dedupeKey` (optional). **201** `{id}`, or **200** with the existing id when `(source, dedupeKey)` was already delivered, so retries are harmless |
| `POST /internal/notifications/resolve` | `{source, referenceType, referenceId}`: the thing these notifications asked about was dealt with (e.g. an invitation answered or withdrawn). They are marked resolved and read, and the client stops offering actions |

`link` must be an in-app path (`/family-members`). External URLs, `//host` and `/\host` are rejected,
so a notification can never send someone to another site.

Notification texts are shown on screen (top bar, dashboard). Senders must **never put clinical
details** in `title` or `body`.

## Data

Table `notification.notifications` (`db/migration/V1__notifications.sql`). `recipient_user_id` is a
logical reference to admin_api's users (no cross-service foreign key). Rows older than
`NOTIFICATION_RETENTION` (default 365 days) are deleted by a daily job.

## Senders today

| Service | Types |
|---|---|
| family_api | `FAMILY_INVITATION_RECEIVED` (to the invitee, actionable), `FAMILY_INVITATION_ACCEPTED`, `FAMILY_INVITATION_DECLINED`, `FAMILY_INVITATION_EXPIRED` (to the inviter), `FAMILY_MEMBER_REMOVED` (to a linked member who was removed), `FAMILY_NETWORK_DELETED` (to the linked members of a deleted network) |

family_api writes each notification to an outbox table in the same transaction as the change and
delivers it in order with retries, so notifications survive notification_api being briefly down.
New senders should do the same.
