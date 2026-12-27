-- A network's owner can now delete it (not only archive it). Deleting is a soft delete: the network
-- disappears for everyone, while its rows stay for the audit history.

ALTER TABLE family_groups ADD COLUMN deleted_at TIMESTAMPTZ;

ALTER TABLE family_groups DROP CONSTRAINT ck_family_groups_status;
ALTER TABLE family_groups ADD CONSTRAINT ck_family_groups_status CHECK (status IN ('ACTIVE', 'ARCHIVED', 'DELETED'));

-- An archived network that is later deleted keeps its archived_at.
ALTER TABLE family_groups DROP CONSTRAINT ck_family_groups_archived;
ALTER TABLE family_groups ADD CONSTRAINT ck_family_groups_archived CHECK (status <> 'ARCHIVED' OR archived_at IS NOT NULL);
ALTER TABLE family_groups ADD CONSTRAINT ck_family_groups_deleted CHECK ((status = 'DELETED') = (deleted_at IS NOT NULL));
