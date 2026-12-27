package com.suvadhari.familyapi.model;

public enum FamilyGroupStatus {
    ACTIVE,
    /** Read-only for its owner, hidden from everyone else. Nothing is deleted. */
    ARCHIVED,
    /** Deleted by its owner: gone for everyone. The rows are kept only for the audit history. */
    DELETED
}
