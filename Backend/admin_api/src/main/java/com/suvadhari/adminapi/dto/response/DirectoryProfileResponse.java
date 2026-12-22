package com.suvadhari.adminapi.dto.response;

import java.util.UUID;

import com.suvadhari.adminapi.model.DirectoryEntry;
import com.suvadhari.adminapi.model.Gender;
import com.suvadhari.adminapi.model.UserStatus;

/**
 * Internal directory entry for other services (e.g. family_api). Deliberately minimal: name,
 * gender, patient ID and whether the account is active. Never e-mail, phone, address, birth
 * date, national ID or anything clinical.
 */
public record DirectoryProfileResponse(UUID userId, String patientId, String firstName, String lastName, Gender gender,
                                       boolean active) {

    public static DirectoryProfileResponse from(DirectoryEntry e) {
        return new DirectoryProfileResponse(e.userId(), e.patientId(), e.firstName(), e.lastName(), e.gender(),
                e.status() == UserStatus.ACTIVE);
    }
}
