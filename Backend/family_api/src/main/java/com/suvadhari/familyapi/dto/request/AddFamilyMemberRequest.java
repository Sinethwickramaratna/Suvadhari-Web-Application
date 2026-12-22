package com.suvadhari.familyapi.dto.request;

import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.model.FamilyRelation;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Adds a person to a network, optionally connecting them in the same step:
 * "the new person is the {@code relation} of {@code relativeOfMemberId}".
 *
 * @param firstName            required; no national ID or other identifier is asked for
 * @param relation             FATHER, MOTHER, BROTHER, SISTER, HUSBAND, WIFE, SON, DAUGHTER (or neutral words)
 * @param relativeOfMemberId   the existing member the relation is relative to (usually the caller)
 * @param parentageType        for parent / child / sibling relations; parents and children default to BIOLOGICAL
 * @param shareParents         sibling relations only: instead of a bare sibling link, connect the new
 *                             person to the anchor's recorded biological parents (siblinghood is then derived)
 * @param coParentMemberId     child relations only: the child's other parent, also connected
 * @param invitePatientId      if this relative already has a CHMS account: invite them to confirm and link it
 */
public record AddFamilyMemberRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name can be at most 100 characters") String firstName,
        @Size(max = 100, message = "Last name can be at most 100 characters") String lastName,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        Gender gender,
        FamilyRelation relation,
        UUID relativeOfMemberId,
        ParentageType parentageType,
        Boolean shareParents,
        UUID coParentMemberId,
        @Pattern(regexp = "^[A-Za-z]{2}[0-9]{10}[Pp]$", message = "Patient IDs look like AP1995519001P")
        String invitePatientId) {

    public boolean sharesParents() {
        return Boolean.TRUE.equals(shareParents);
    }
}
