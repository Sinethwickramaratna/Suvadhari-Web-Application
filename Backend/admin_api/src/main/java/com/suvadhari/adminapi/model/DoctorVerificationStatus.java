package com.suvadhari.adminapi.model;

/** doctor_profiles.verification_status: new doctors start PENDING until their licence is checked. */
public enum DoctorVerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED
}
