package com.suvadhari.familyapi.dto.request;

import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.model.FamilyRelation;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/**
 * Connects two existing members. Give either
 * <ul>
 *   <li>{@code relationshipType}: memberA PARENT_OF memberB (A = parent), or SPOUSE_OF / SIBLING_OF; or</li>
 *   <li>{@code relation}: "memberA is the FATHER / WIFE / SON / ... of memberB".</li>
 * </ul>
 */
public record CreateRelationshipRequest(
        @NotNull(message = "Please choose the first person") UUID memberAId,
        @NotNull(message = "Please choose the second person") UUID memberBId,
        RelationshipType relationshipType,
        FamilyRelation relation,
        ParentageType parentageType,
        UnionStatus unionStatus,
        LocalDate effectiveFrom,
        LocalDate effectiveTo) {

    @AssertTrue(message = "Give either a relationship type or a relation, not both")
    public boolean isExactlyOneKindGiven() {
        return (relationshipType == null) != (relation == null);
    }
}
