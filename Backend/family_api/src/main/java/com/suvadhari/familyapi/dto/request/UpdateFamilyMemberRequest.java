package com.suvadhari.familyapi.dto.request;

import java.time.LocalDate;

import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.Gender;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Profile fields apply to members without a linked account (a linked account is the source of
 * truth for its own profile). {@code accessRole} (MANAGER / VIEWER) can be changed by the owner
 * for linked members. Omitted (null) fields are left unchanged.
 */
public record UpdateFamilyMemberRequest(
        @Size(min = 1, max = 100, message = "First name must be 1 to 100 characters") String firstName,
        @Size(max = 100, message = "Last name can be at most 100 characters") String lastName,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        Gender gender,
        AccessRole accessRole) {

    public boolean changesProfile() {
        return firstName != null || lastName != null || dateOfBirth != null || gender != null;
    }
}
