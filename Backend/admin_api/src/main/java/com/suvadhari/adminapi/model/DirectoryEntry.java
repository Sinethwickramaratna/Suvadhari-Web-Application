package com.suvadhari.adminapi.model;

import java.util.UUID;

/** A patient as other Suvadhari services may see them (internal directory): no contact, ID or clinical data. */
public record DirectoryEntry(UUID userId, String patientId, String firstName, String lastName, Gender gender,
                             UserStatus status) {
}
