package com.suvadhari.familyapi.model;

public enum RelationshipStatus {
    ACTIVE,
    /** Deleted by a user (soft delete, kept for the audit trail). */
    REMOVED
}
