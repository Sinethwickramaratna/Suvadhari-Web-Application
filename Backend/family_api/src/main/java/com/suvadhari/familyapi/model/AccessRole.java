package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/**
 * What a linked account may do in one family network. Relationship information only:
 * no role here grants any access to anyone's medical records.
 */
public enum AccessRole {
    /** The creator: everything, including archiving the network and granting MANAGER. */
    OWNER,
    /** May add, edit and remove members, relationships and invitations. */
    MANAGER,
    /** May view the network. Default for a user who accepted an invitation. */
    VIEWER,
    /** Unlinked members (no account): no access. */
    NONE;

    public boolean canView() {
        return this != NONE;
    }

    public boolean canEdit() {
        return this == OWNER || this == MANAGER;
    }

    @JsonCreator
    public static AccessRole fromValue(String value) {
        return Enums.parse(AccessRole.class, value);
    }
}
