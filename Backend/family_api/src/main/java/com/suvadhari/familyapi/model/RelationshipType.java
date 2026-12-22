package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/**
 * The connections that are actually stored. Everything else (grandparents, cousins, in-laws...)
 * is derived from these.
 */
public enum RelationshipType {
    /** Directed: member A is the parent, member B the child. */
    PARENT_OF(false),
    /** Symmetric. A person may have several over a lifetime (see {@link UnionStatus}). */
    SPOUSE_OF(true),
    /** Symmetric. Only for siblings whose shared parents are not recorded; otherwise siblings are derived. */
    SIBLING_OF(true);

    private final boolean symmetric;

    RelationshipType(boolean symmetric) {
        this.symmetric = symmetric;
    }

    public boolean isSymmetric() {
        return symmetric;
    }

    @JsonCreator
    public static RelationshipType fromValue(String value) {
        return Enums.parse(RelationshipType.class, value);
    }
}
