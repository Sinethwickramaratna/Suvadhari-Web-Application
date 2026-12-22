package com.suvadhari.familyapi.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.FamilyGroupStatus;

/** A network as the caller sees it, including their own member record and access in it. */
public record FamilyGroupResponse(
        UUID id,
        String familyName,
        String description,
        FamilyGroupStatus status,
        UUID myMemberId,
        AccessRole myAccessRole,
        long memberCount,
        Instant createdAt,
        Instant updatedAt,
        Instant archivedAt) {
}
