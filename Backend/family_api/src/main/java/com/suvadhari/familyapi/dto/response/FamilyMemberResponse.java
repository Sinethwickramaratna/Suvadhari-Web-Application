package com.suvadhari.familyapi.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.Gender;

/**
 * A member, with only the details the caller may see. Relationship information only: there is
 * never anything clinical here. Null fields are omitted from the JSON.
 *
 * @param dateOfBirth       only for members without an account, and only to the network's editors
 * @param birthYear         only for members without an account
 * @param accessRole        only for members linked to an account
 * @param pendingInvitation only to the network's editors
 */
public record FamilyMemberResponse(
        UUID id,
        UUID familyGroupId,
        String displayName,
        String firstName,
        String lastName,
        Gender gender,
        Integer birthYear,
        LocalDate dateOfBirth,
        @JsonProperty("isRegisteredUser") boolean registeredUser,
        @JsonProperty("isCurrentUser") boolean currentUser,
        AccessRole accessRole,
        PendingInvitationSummary pendingInvitation,
        Instant createdAt) {
}
