package com.suvadhari.familyapi.model;

public enum MemberStatus {
    ACTIVE,
    /** Taken out of the network (soft delete, kept for the audit trail). */
    REMOVED
}
