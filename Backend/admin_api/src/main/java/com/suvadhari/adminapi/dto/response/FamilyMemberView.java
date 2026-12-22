package com.suvadhari.adminapi.dto.response;

import java.time.Instant;

/** A linked family member. {@code details} is null if that patient no longer exists. */
public record FamilyMemberView(String patientId, String relationship, Instant addedAt, PatientSearchResult details) {
}
