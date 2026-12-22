package com.suvadhari.familyapi.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

/**
 * A stored connection. For PARENT_OF, memberA is the parent and memberB the child.
 * {@code label} describes memberA's role, e.g. "Mother", "Adoptive father", "Spouses".
 */
public record RelationshipResponse(
        UUID id,
        UUID familyGroupId,
        UUID memberAId,
        UUID memberBId,
        RelationshipType relationshipType,
        ParentageType parentageType,
        UnionStatus unionStatus,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        String label,
        Instant createdAt) {
}
