package com.suvadhari.familyapi.model;

public enum InvitationStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    EXPIRED,
    /** Withdrawn by the network, or the member slot / network went away. */
    CANCELLED
}
