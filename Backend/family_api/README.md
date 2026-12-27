# family_api

The **Family Network** microservice of Suvadhari (CHMS). Patients build a family network, add relatives
(registered CHMS users or not), connect them as parents, spouses and siblings, and see the whole
family as a tree. Every wider relation (grandparents, aunts and uncles, cousins, in-laws,
grandchildren, nephews and nieces…) is **derived** from those direct connections and never stored.

- Spring Boot 4 · Java 17 · PostgreSQL (schema `family` in the shared `suvadhari` database) · Flyway
- Base package `com.suvadhari.familyapi` · port **5001** (`FAMILY_API_PORT`)
- Accepts the access tokens issued by [admin_api](../admin_api/) (same `JWT_SECRET`, issuer `suvadhari`)

## Run locally

1. Nothing to create: on start-up Flyway creates the `family` schema in the `suvadhari` database (the one
   admin_api uses) and its tables inside it.
2. `cp .env.example .env` and fill it in. `JWT_SECRET` must equal admin_api's. For the patient directory, set
   the same random value as `INTERNAL_API_KEY` in admin_api's `.env` and `ADMIN_API_INTERNAL_API_KEY` here.
3. `mvn spring-boot:run` (or `docker compose up --build family-api` from `Web/`).
4. Client: `VITE_FAMILY_API_BASE_URL=http://localhost:5001/api` in `Client/.env`. The page is *Family Members*
   (`/family-members`) in the patient portal.

Tests: `mvn test` (embedded PostgreSQL, so no database or Docker is needed).

## Architecture

```
Client (React Flow tree) ──Bearer JWT──▶ family_api ──X-Internal-Api-Key──▶ admin_api /internal/directory
                                             │                                (names, gender, patient ID)
                                             ▼
                         PostgreSQL suvadhari ─ schema "family"   (admin_api: schema "public")
```

- **Own data only.** `user_id` is a logical reference to admin_api's users: there are no cross-service
  foreign keys, and this service never reads admin_api's tables, even though they are in the same database. Names and gender of linked accounts
  come from admin_api's internal directory; if it is down, stored names are shown and invitations
  answer 503.
- **No account or patient record is ever created or deleted here.** Removing a member, a relationship or
  a whole network only changes family data, and removals are soft (rows are kept as `REMOVED`/`ARCHIVED`).
- **Audit.** Every change is written to `family_audit_events` (append-only: a trigger rejects UPDATE/DELETE).

### Database

The service shares the `suvadhari` database with admin_api but owns only the **`family` schema**
(`FAMILY_DB_SCHEMA`). admin_api owns `public`.

- Flyway creates the schema and keeps this service's migration history in `family.flyway_schema_history`,
  separate from admin_api's `public.flyway_schema_history`, so the two services migrate independently.
- Every connection's `search_path` is just `family` (`spring.datasource.hikari.schema`), and Hibernate
  validates against that schema. Unqualified SQL can therefore never reach admin_api's tables.
  `SchemaIsolationTest` checks this against a database that already contains admin_api-like objects,
  including a decoy `public.family_groups`.

For production, give the service a login that can use only its own schema:

```sql
CREATE ROLE family_api LOGIN PASSWORD '...';
CREATE SCHEMA family AUTHORIZATION family_api;   -- owned by family_api, so Flyway can migrate it
```

A new role gets no privileges on admin_api's tables, so `family_api` cannot read them. Do not grant it
any, and do not grant admin_api's tables to `PUBLIC`. Then set `POSTGRES_USER=family_api` and its
password in this service's `.env`. Locally, the shared `postgres` login works as is.

### Tables (`db/migration/V1__family_network_schema.sql`)

| Table | Holds |
|---|---|
| `family_groups` | A network: name, description, `ACTIVE`/`ARCHIVED` |
| `family_members` | A person in a network. `user_id` is null for relatives without a CHMS account; no national ID or other sensitive identifier is asked for. `access_role` OWNER / MANAGER / VIEWER / NONE |
| `family_relationships` | Direct connections only: `PARENT_OF` (A is parent of B, with `parentage_type` BIOLOGICAL / ADOPTIVE / STEP / LEGAL_GUARDIAN), `SPOUSE_OF` (with `union_status` CURRENT / SEPARATED / DIVORCED / WIDOWED and optional dates) and `SIBLING_OF` (only when the parents are not recorded) |
| `family_invitations` | PENDING / ACCEPTED / REJECTED / EXPIRED / CANCELLED |
| `family_audit_events` | Who did what, when |

There is deliberately **no family medical history table**.

The database enforces the core rules as well, so they hold even if the service is bypassed: no
self-links, members of the same network only (composite foreign keys), one live copy of each
connection, symmetric links stored in canonical order, parentage only on parent links, one owner per
network, and an account linked at most once per network.

## Deriving relationships

`FamilyRelationshipDerivationService` loads a network's members and live connections (two indexed
queries) and `KinshipCalculator` walks the graph in memory, up to 4 generations up and down:

- Up through parents, then down through children: (1 up, 1 down) = sibling, (2, 0) = grandparent,
  (2, 1) = aunt/uncle, (2, 2) = first cousin, (0, 2) = grandchild, (1, 2) = niece/nephew, and so on
  (great-, second cousin, "once removed").
- **Lineage** is kept along the path: biological, adoptive, step, or legal guardian. Only all-biological
  paths are **hereditary**. Half-siblings (one shared parent) are recognised. Legal guardianship is shown
  as guardian/ward and is never extended further.
- Explicit `SIBLING_OF` links are not transitive.
- Spouses: current and former (divorced, widowed, or with an end date) are both shown. In-laws are
  derived only through **current** spouses.
- **Paternal/maternal** sides only when the connecting parent's gender is known. Labels are gender-neutral
  ("Parent", "Sibling", "Cousin") when the relative's gender is unknown.
- Multiple parents (e.g. biological plus adoptive or step) and multiple spouses over time are supported.
  A person can have at most two biological parents.
- Validation uses a recursive CTE (`FamilyRelationshipRepository.isDescendant`) to refuse cycles: nobody
  can become their own ancestor, and nobody can marry or be a sibling of their own ancestor or descendant.
  Validations for a network run under a row lock on that network, so concurrent edits cannot slip past them.

## REST API (`/api`, role PATIENT)

Non-members get **404** for a network and everything in it, so its existence is not revealed.
Viewers can read but not change anything (403).

| Method & path | |
|---|---|
| `POST /family-groups` · `GET /family-groups` · `GET/PUT /family-groups/{id}` | Create (creator becomes OWNER, linked to their account), list, read, rename (owner / managers) |
| `POST /family-groups/{id}/archive` · `DELETE /family-groups/{id}` | Owner only. Archive: read-only, hidden from everyone but the owner. Delete: gone for everyone (rows kept for the audit history, open invitations withdrawn, linked members notified). Managers and viewers can instead leave: `DELETE /family-members/{their own member id}` |
| `POST /family-groups/{id}/members` | Add a person and, optionally in the same request, connect them: `relation` (FATHER, MOTHER, PARENT, SON, DAUGHTER, CHILD, BROTHER, SISTER, SIBLING, HUSBAND, WIFE, SPOUSE) of `relativeOfMemberId`, `parentageType` (required for parents and children, never assumed), `coParentMemberId`, `shareParents` (links a new sibling to the anchor's recorded parents), and `invitePatientId` |
| `GET /family-groups/{id}/members` · `GET/PUT/DELETE /family-members/{id}` | List, read, edit an unlinked relative or change a linked member's access (owner only), remove. A linked member removing themselves leaves the network |
| `POST /family-groups/{id}/relationships` · `GET /family-groups/{id}/relationships` · `DELETE /family-relationships/{id}` | Connect two members (`relationshipType`, or `relation`: "A is the {relation} of B"), list, remove (both people stay) |
| `GET /family-groups/{id}/tree?rootMemberId=` | Nodes and edges for React Flow. Stored edges plus derived ones (`isDerived`, `label`); nodes carry `relationToRoot`, `generation`, `isRegisteredUser`, `isHereditary` |
| `GET /family-members/{id}/relatives?hereditaryOnly=` · `GET /family-members/{id}/relationships` | Everyone related to a member, with labels |
| `POST /family-invitations` · `GET /family-invitations/my-invitations` · `POST /family-invitations/{id}/accept|reject|cancel` | Consent-based linking |

**Change from the original spec:** the tree endpoint takes `rootMemberId` (a family member id) instead of
`patientId`, because a network can contain people with no patient ID. It defaults to the caller.

### Invitations and consent

A registered patient is linked to a family member **only after they accept an invitation**, which is
sent to their patient ID. Members are never linked automatically from matching names or other weak
identity details. On acceptance the account becomes a VIEWER of the network. Invitations expire after
14 days (an hourly job marks them EXPIRED). Removing the member or archiving the network cancels open
invitations.

### Notifications

family_api tells people what happened through [notification_api](../notification_api/):

| When | Who is notified | Type |
|---|---|---|
| An invitation is sent | the invitee: "Kasun Perera invited you to join “Perera family” as their father." (Accept/Decline in the bell) | `FAMILY_INVITATION_RECEIVED` |
| It is accepted | the inviter: "Nimal Perera accepted your invitation … and is now linked as Thaththa Perera." | `FAMILY_INVITATION_ACCEPTED` |
| It is declined | the inviter, naming only the person they recorded, not the account holder | `FAMILY_INVITATION_DECLINED` |
| It expires | the inviter | `FAMILY_INVITATION_EXPIRED` |
| The owner deletes the network | every linked member except the owner | `FAMILY_NETWORK_DELETED` |
| A linked member is removed by an owner or manager | the removed person: "Kasun Perera removed you from the family network “Perera family”. Your CHMS account and medical records are not affected." (not sent when someone leaves by themselves) | `FAMILY_MEMBER_REMOVED` |

When an invitation is answered, withdrawn or expires, or its member or network is removed, the
invitee's notification is *resolved* (no more Accept/Decline). Notifications are written to the
`notification_outbox` table in the same transaction as the change (`V2__notification_outbox.sql`)
and delivered by a background job every few seconds, in order, retrying with backoff (5 s up to
1 h apart, `max-attempts` 30) while notification_api is unreachable. Nothing is sent for a change
that was rolled back. Settings: `NOTIFICATION_API_INTERNAL_URL`, `NOTIFICATION_API_INTERNAL_API_KEY`.

## Privacy and clinical data

- Membership in a family network **grants no access to anyone's medical records**. This service stores
  and returns relationship information only. Its responses contain no clinical fields, and it has no
  clinical endpoints.
- Visible to other members: names, gender, birth year of unlinked relatives, and relations. A linked
  account's birth date, patient ID and contact details are never shared. A full date of birth for
  unlinked relatives is shown only to owners and managers.
- Unregistered relatives have no medical data, and nothing is generated or assumed about them.
- `GET /internal/family/users/{userId}/biological-relatives?maxDegree=3` (service key only, not user tokens)
  returns only a user's **registered, biological** relatives with kinship and degree, and no medical data.
  It exists so a future clinical service can offer family-history information. That service must
  enforce its own authorization and the relative's **consent** before reading any record, and it must
  never diagnose from family relationships. Nothing in family_api reads or links medical records.

## Configuration

See [.env.example](.env.example). Main variables: `FAMILY_API_PORT`, `POSTGRES_*` (database
`suvadhari`), `FAMILY_DB_SCHEMA` (default `family`), `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, `ADMIN_API_INTERNAL_URL`,
`ADMIN_API_INTERNAL_API_KEY`, `NOTIFICATION_API_INTERNAL_URL`, `NOTIFICATION_API_INTERNAL_API_KEY`,
`INTERNAL_API_KEY` and `FAMILY_*` limits.

## Legacy feature

admin_api still has the older MongoDB "family" list (`/api/patient/family/*`). It was left untouched,
so no data is lost, but the client no longer uses it. It can be retired once any data worth keeping
has been moved into a family network.
