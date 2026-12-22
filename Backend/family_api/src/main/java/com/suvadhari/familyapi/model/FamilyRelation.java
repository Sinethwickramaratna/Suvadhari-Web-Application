package com.suvadhari.familyapi.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.suvadhari.familyapi.common.util.Enums;

/**
 * The words patients use when adding a relative: "X is the FATHER of Y". Each maps to one stored
 * connection type, its direction, and (for gendered words) the relative's gender.
 */
public enum FamilyRelation {
    FATHER(RelationshipType.PARENT_OF, Gender.MALE, true),
    MOTHER(RelationshipType.PARENT_OF, Gender.FEMALE, true),
    PARENT(RelationshipType.PARENT_OF, null, true),
    SON(RelationshipType.PARENT_OF, Gender.MALE, false),
    DAUGHTER(RelationshipType.PARENT_OF, Gender.FEMALE, false),
    CHILD(RelationshipType.PARENT_OF, null, false),
    BROTHER(RelationshipType.SIBLING_OF, Gender.MALE, true),
    SISTER(RelationshipType.SIBLING_OF, Gender.FEMALE, true),
    SIBLING(RelationshipType.SIBLING_OF, null, true),
    HUSBAND(RelationshipType.SPOUSE_OF, Gender.MALE, true),
    WIFE(RelationshipType.SPOUSE_OF, Gender.FEMALE, true),
    SPOUSE(RelationshipType.SPOUSE_OF, null, true);

    private final RelationshipType type;
    private final Gender impliedGender;
    /** For PARENT_OF: true when the relative is the parent (member A). Irrelevant for symmetric types. */
    private final boolean relativeIsMemberA;

    FamilyRelation(RelationshipType type, Gender impliedGender, boolean relativeIsMemberA) {
        this.type = type;
        this.impliedGender = impliedGender;
        this.relativeIsMemberA = relativeIsMemberA;
    }

    public RelationshipType type() {
        return type;
    }

    /** The gender the word implies, or null for the neutral words (PARENT, CHILD, SIBLING, SPOUSE). */
    public Gender impliedGender() {
        return impliedGender;
    }

    /** "relative is FATHER of anchor" -> (parent = relative, child = anchor). */
    public boolean relativeIsMemberA() {
        return relativeIsMemberA;
    }

    public boolean isSibling() {
        return type == RelationshipType.SIBLING_OF;
    }

    public boolean isChild() {
        return type == RelationshipType.PARENT_OF && !relativeIsMemberA;
    }

    @JsonCreator
    public static FamilyRelation fromValue(String value) {
        return Enums.parse(FamilyRelation.class, value);
    }
}
