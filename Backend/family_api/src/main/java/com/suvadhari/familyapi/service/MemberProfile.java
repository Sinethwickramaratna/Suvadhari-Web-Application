package com.suvadhari.familyapi.service;

import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;

/**
 * How a member is presented: from the linked account when there is one (the authoritative
 * source), otherwise from what the family entered.
 *
 * @param dateOfBirth only for members without an account
 */
public record MemberProfile(UUID memberId, String firstName, String lastName, Gender gender, LocalDate dateOfBirth,
                            boolean fromAccount) {

    public String displayName() {
        return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
    }

    public Integer birthYear() {
        return dateOfBirth == null ? null : dateOfBirth.getYear();
    }
}
