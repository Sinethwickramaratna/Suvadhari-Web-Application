-- =============================================================================
-- Suvadhari family_api: family networks (PostgreSQL, this service's own database)
--
-- Only the real connections are stored: who is whose parent, spouse or (when the
-- parents are not known) sibling. Grandparents, aunts, cousins, in-laws... are
-- derived at read time by FamilyRelationshipDerivationService and never stored.
--
-- users live in admin_api's database. user_id / created_by / invited_* columns
-- hold admin_api users.user_id values: logical references that cannot be foreign
-- keys across services. Consent-based linking (family_invitations) is the only
-- way a user_id is ever written to family_members.
--
-- Every table carries created_at / updated_at / created_by / updated_by
-- (same meaning as in admin_api; the user columns are not foreign keys).
-- No medical data is stored in this database.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- family_groups: an organisational container. Members are not assumed to be
-- related; only family_relationships says who is related to whom.
-- -----------------------------------------------------------------------------
CREATE TABLE family_groups (
    id          UUID         PRIMARY KEY,
    family_name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    archived_at TIMESTAMPTZ,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  UUID         NOT NULL,
    updated_by  UUID,
    CONSTRAINT ck_family_groups_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_family_groups_archived CHECK ((status = 'ARCHIVED') = (archived_at IS NOT NULL)),
    CONSTRAINT ck_family_groups_name CHECK (length(btrim(family_name)) > 0)
);
CREATE INDEX ix_family_groups_created_by ON family_groups (created_by);

-- -----------------------------------------------------------------------------
-- family_members: a person in one family network.
--   user_id NULL      -> a relative who is not (or not yet) linked to a CHMS account.
--   user_id NOT NULL  -> linked to an existing account, only after that user accepted
--                        an invitation (or is the network's creator). The account is the
--                        authoritative source of the profile; first/last name here are
--                        how the family entered the person, kept as a fallback.
-- access_role: what the linked user may do in this network (unlinked members: NONE).
-- No national identity number or other sensitive identifier is collected.
-- -----------------------------------------------------------------------------
CREATE TABLE family_members (
    id                 UUID         PRIMARY KEY,
    family_group_id    UUID         NOT NULL REFERENCES family_groups (id),
    user_id            UUID,
    first_name         VARCHAR(100) NOT NULL,
    last_name          VARCHAR(100),
    date_of_birth      DATE,
    gender             VARCHAR(10),
    is_registered_user BOOLEAN      NOT NULL DEFAULT FALSE,
    access_role        VARCHAR(20)  NOT NULL DEFAULT 'NONE',
    member_status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    removed_at         TIMESTAMPTZ,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by         UUID         NOT NULL,
    updated_by         UUID,
    -- target of the composite foreign keys below: "this member, in this group"
    CONSTRAINT uq_family_members_id_group UNIQUE (id, family_group_id),
    CONSTRAINT ck_family_members_gender CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER')),
    CONSTRAINT ck_family_members_access_role CHECK (access_role IN ('OWNER', 'MANAGER', 'VIEWER', 'NONE')),
    CONSTRAINT ck_family_members_status CHECK (member_status IN ('ACTIVE', 'REMOVED')),
    CONSTRAINT ck_family_members_removed CHECK ((member_status = 'REMOVED') = (removed_at IS NOT NULL)),
    CONSTRAINT ck_family_members_registered CHECK (is_registered_user = (user_id IS NOT NULL)),
    -- only a linked account can hold access to the network
    CONSTRAINT ck_family_members_access_needs_account CHECK (user_id IS NOT NULL OR access_role = 'NONE'),
    CONSTRAINT ck_family_members_first_name CHECK (length(btrim(first_name)) > 0)
);
-- one person (account) appears at most once per network
CREATE UNIQUE INDEX uq_family_members_group_user
    ON family_members (family_group_id, user_id)
    WHERE user_id IS NOT NULL AND member_status = 'ACTIVE';
-- exactly one owner per network (the creator's own member record)
CREATE UNIQUE INDEX uq_family_members_group_owner
    ON family_members (family_group_id)
    WHERE access_role = 'OWNER' AND member_status = 'ACTIVE';
CREATE INDEX ix_family_members_group ON family_members (family_group_id) WHERE member_status = 'ACTIVE';
-- "which networks can this user open?"
CREATE INDEX ix_family_members_user ON family_members (user_id) WHERE user_id IS NOT NULL AND member_status = 'ACTIVE';

-- -----------------------------------------------------------------------------
-- family_relationships: the stored connections.
--   PARENT_OF  directed:  member_a_id = parent, member_b_id = child.
--              parentage_type is required (BIOLOGICAL / ADOPTIVE / STEP / LEGAL_GUARDIAN).
--   SPOUSE_OF  symmetric: stored once, with member_a_id < member_b_id.
--              union_status + effective dates keep past marriages (no "one spouse" limit).
--   SIBLING_OF symmetric: stored once, with member_a_id < member_b_id. Only used when
--              the shared parents are not recorded; otherwise siblings are derived.
--              parentage_type, if known: BIOLOGICAL / ADOPTIVE / STEP.
-- Removing a relationship marks it REMOVED (kept for the audit trail); it never touches
-- the members, let alone the users behind them.
-- -----------------------------------------------------------------------------
CREATE TABLE family_relationships (
    id                UUID        PRIMARY KEY,
    family_group_id   UUID        NOT NULL REFERENCES family_groups (id),
    member_a_id       UUID        NOT NULL,
    member_b_id       UUID        NOT NULL,
    relationship_type VARCHAR(20) NOT NULL,
    parentage_type    VARCHAR(20),
    union_status      VARCHAR(20),
    effective_from    DATE,
    effective_to      DATE,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    removed_at        TIMESTAMPTZ,
    version           BIGINT      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by        UUID        NOT NULL,
    updated_by        UUID,
    -- both ends must be members of the relationship's own network
    CONSTRAINT fk_family_relationships_member_a FOREIGN KEY (member_a_id, family_group_id)
        REFERENCES family_members (id, family_group_id),
    CONSTRAINT fk_family_relationships_member_b FOREIGN KEY (member_b_id, family_group_id)
        REFERENCES family_members (id, family_group_id),
    CONSTRAINT ck_family_relationships_type CHECK (relationship_type IN ('PARENT_OF', 'SPOUSE_OF', 'SIBLING_OF')),
    CONSTRAINT ck_family_relationships_not_self CHECK (member_a_id <> member_b_id),
    -- symmetric connections have one canonical direction, so a duplicate cannot hide as (b, a)
    CONSTRAINT ck_family_relationships_symmetric_order
        CHECK (relationship_type = 'PARENT_OF' OR member_a_id < member_b_id),
    -- The explicit IS NOT NULL tests matter: "NULL IN (...)" is NULL, and a CHECK passes on NULL.
    CONSTRAINT ck_family_relationships_parentage CHECK (
        (relationship_type = 'PARENT_OF' AND parentage_type IS NOT NULL
            AND parentage_type IN ('BIOLOGICAL', 'ADOPTIVE', 'STEP', 'LEGAL_GUARDIAN'))
        OR (relationship_type = 'SIBLING_OF'
            AND (parentage_type IS NULL OR parentage_type IN ('BIOLOGICAL', 'ADOPTIVE', 'STEP')))
        OR (relationship_type = 'SPOUSE_OF' AND parentage_type IS NULL)),
    CONSTRAINT ck_family_relationships_union_status CHECK (
        (relationship_type = 'SPOUSE_OF' AND union_status IS NOT NULL
            AND union_status IN ('CURRENT', 'SEPARATED', 'DIVORCED', 'WIDOWED'))
        OR (relationship_type <> 'SPOUSE_OF' AND union_status IS NULL)),
    CONSTRAINT ck_family_relationships_dates
        CHECK (effective_to IS NULL OR effective_from IS NULL OR effective_to >= effective_from),
    CONSTRAINT ck_family_relationships_status CHECK (status IN ('ACTIVE', 'REMOVED')),
    CONSTRAINT ck_family_relationships_removed CHECK ((status = 'REMOVED') = (removed_at IS NOT NULL))
);
-- no duplicate live connection (also the "children of" lookup: member_a_id is the leading column)
CREATE UNIQUE INDEX uq_family_relationships_active
    ON family_relationships (member_a_id, member_b_id, relationship_type)
    WHERE status = 'ACTIVE';
-- "parents of" lookups and the recursive ancestry walk
CREATE INDEX ix_family_relationships_member_b
    ON family_relationships (member_b_id, relationship_type)
    WHERE status = 'ACTIVE';
-- loading one network's graph in a single indexed read
CREATE INDEX ix_family_relationships_group
    ON family_relationships (family_group_id)
    WHERE status = 'ACTIVE';

-- -----------------------------------------------------------------------------
-- family_invitations: consent step before an existing account is linked to a member.
-- -----------------------------------------------------------------------------
CREATE TABLE family_invitations (
    id                UUID        PRIMARY KEY,
    family_group_id   UUID        NOT NULL REFERENCES family_groups (id),
    family_member_id  UUID        NOT NULL,
    invited_by        UUID        NOT NULL,
    invited_user_id   UUID        NOT NULL,
    invitation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    expires_at        TIMESTAMPTZ NOT NULL,
    responded_at      TIMESTAMPTZ,
    accepted_at       TIMESTAMPTZ,
    version           BIGINT      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by        UUID        NOT NULL,
    updated_by        UUID,
    CONSTRAINT fk_family_invitations_member FOREIGN KEY (family_member_id, family_group_id)
        REFERENCES family_members (id, family_group_id),
    CONSTRAINT ck_family_invitations_status
        CHECK (invitation_status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT ck_family_invitations_not_self CHECK (invited_by <> invited_user_id),
    CONSTRAINT ck_family_invitations_accepted
        CHECK ((invitation_status = 'ACCEPTED') = (accepted_at IS NOT NULL)),
    CONSTRAINT ck_family_invitations_responded
        CHECK (invitation_status = 'PENDING' OR responded_at IS NOT NULL)
);
-- one open invitation per member slot, and per invited user within a network
CREATE UNIQUE INDEX uq_family_invitations_pending_member
    ON family_invitations (family_member_id) WHERE invitation_status = 'PENDING';
CREATE UNIQUE INDEX uq_family_invitations_pending_user
    ON family_invitations (family_group_id, invited_user_id) WHERE invitation_status = 'PENDING';
CREATE INDEX ix_family_invitations_invitee ON family_invitations (invited_user_id, invitation_status);
CREATE INDEX ix_family_invitations_expiry ON family_invitations (expires_at) WHERE invitation_status = 'PENDING';

-- -----------------------------------------------------------------------------
-- family_audit_events: append-only trail of every change and link.
-- Holds ids and relationship types only, never names or other personal details.
-- No foreign keys: the trail must outlive whatever it describes.
-- -----------------------------------------------------------------------------
CREATE TABLE family_audit_events (
    id              UUID        PRIMARY KEY,
    family_group_id UUID        NOT NULL,
    actor_user_id   UUID,                   -- NULL = the system (e.g. invitation expiry)
    action          VARCHAR(40) NOT NULL,
    target_type     VARCHAR(30) NOT NULL,
    target_id       UUID        NOT NULL,
    details         JSONB       NOT NULL DEFAULT '{}'::jsonb,
    occurred_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_family_audit_events_group_time ON family_audit_events (family_group_id, occurred_at DESC);
CREATE INDEX ix_family_audit_events_target ON family_audit_events (target_id);

CREATE FUNCTION family_audit_events_append_only() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'family_audit_events is append-only';
END;
$$;

CREATE TRIGGER trg_family_audit_events_append_only
    BEFORE UPDATE OR DELETE ON family_audit_events
    FOR EACH ROW EXECUTE FUNCTION family_audit_events_append_only();
