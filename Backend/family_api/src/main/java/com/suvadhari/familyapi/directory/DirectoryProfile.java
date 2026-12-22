package com.suvadhari.familyapi.directory;

import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;

/**
 * The minimum this service needs to know about a registered patient, as admin_api's directory
 * returns it. Deliberately no contact details, national ID, birth date or anything clinical.
 */
public record DirectoryProfile(UUID userId, String patientId, String firstName, String lastName, Gender gender,
                               boolean active) {

    public String displayName() {
        return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
    }
}
