package com.suvadhari.familyapi.validation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.common.util.UuidOrder;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipStatus;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.repository.FamilyRelationshipRepository;

import org.springframework.stereotype.Component;

/**
 * Business rules for a new connection, checked before it is stored. Callers hold the network's row
 * lock (see {@code FamilyAccessService#requireEdit}), so the checks and the insert are atomic.
 * The database repeats the structural rules as constraints (self-links, same network, duplicates,
 * parentage per type), as a last line of defence.
 */
@Component
public class RelationshipRules {

    /** At most two biological parents. Adoptive, step and guardian parents are not limited by this. */
    static final int MAX_BIOLOGICAL_PARENTS = 2;
    /** A generous bound on all recorded parent figures, to stop runaway data. */
    static final int MAX_PARENT_LINKS = 8;

    private final FamilyRelationshipRepository relationships;
    private final FamilyMemberRepository members;

    public RelationshipRules(FamilyRelationshipRepository relationships, FamilyMemberRepository members) {
        this.relationships = relationships;
        this.members = members;
    }

    /** A proposed connection; for PARENT_OF, {@code a} is the parent and {@code b} the child. */
    public record Proposal(UUID familyGroupId, FamilyMember a, FamilyMember b, RelationshipType type,
                           ParentageType parentageType, UnionStatus unionStatus,
                           LocalDate effectiveFrom, LocalDate effectiveTo) {
    }

    public void check(Proposal p) {
        checkMembers(p);
        checkAttributes(p);
        checkNotDuplicate(p);
        switch (p.type()) {
            case PARENT_OF -> checkParentOf(p.a(), p.b(), p.parentageType());
            case SPOUSE_OF, SIBLING_OF -> checkSameGenerationLink(p);
        }
    }

    // --- structure ---------------------------------------------------------------------------------

    private static void checkMembers(Proposal p) {
        FamilyMember a = p.a();
        FamilyMember b = p.b();
        if (a.getId().equals(b.getId())) {
            throw ApiException.badRequest("A person cannot be related to themselves");
        }
        if (!a.isActive() || !b.isActive()) {
            throw ApiException.badRequest("Both people must be current members of the family network");
        }
        if (!a.getFamilyGroupId().equals(p.familyGroupId()) || !b.getFamilyGroupId().equals(p.familyGroupId())) {
            throw ApiException.badRequest("Both people must belong to this family network");
        }
    }

    private static void checkAttributes(Proposal p) {
        switch (p.type()) {
            case PARENT_OF -> {
                if (p.parentageType() == null) {
                    throw ApiException.badRequest("Please say whether this parent is biological, adoptive, a step-parent or a legal guardian");
                }
            }
            case SIBLING_OF -> {
                if (p.parentageType() == ParentageType.LEGAL_GUARDIAN) {
                    throw ApiException.badRequest("Siblings can be biological, adoptive or step siblings");
                }
            }
            case SPOUSE_OF -> {
                if (p.parentageType() != null) {
                    throw ApiException.badRequest("Parentage does not apply to a marriage");
                }
            }
        }
        if (p.type() != RelationshipType.SPOUSE_OF && p.unionStatus() != null) {
            throw ApiException.badRequest("A marriage status only applies to spouses");
        }
        if (p.effectiveFrom() != null && p.effectiveTo() != null && p.effectiveTo().isBefore(p.effectiveFrom())) {
            throw ApiException.badRequest("The end date cannot be before the start date");
        }
        if (p.effectiveTo() != null && p.unionStatus() == UnionStatus.CURRENT) {
            throw ApiException.badRequest("A current marriage cannot have an end date");
        }
    }

    private void checkNotDuplicate(Proposal p) {
        UUID first = p.a().getId();
        UUID second = p.b().getId();
        if (p.type().isSymmetric() && UuidOrder.isBefore(second, first)) {
            UUID swap = first;
            first = second;
            second = swap;
        }
        if (relationships.existsByMemberAIdAndMemberBIdAndTypeAndStatus(first, second, p.type(),
                RelationshipStatus.ACTIVE)) {
            throw ApiException.conflict("This relationship is already recorded");
        }
    }

    // --- parent / child ----------------------------------------------------------------------------

    private void checkParentOf(FamilyMember parent, FamilyMember child, ParentageType parentage) {
        // Cycle: the new parent must not already descend from the child (covers the reverse link too).
        if (relationships.isDescendant(child.getId(), parent.getId())) {
            throw ApiException.badRequest(child.getFirstName() + " is already an ancestor of " + parent.getFirstName()
                    + ", so " + parent.getFirstName() + " cannot be their parent");
        }
        List<FamilyRelationship> existingParents = relationships.findActiveParentLinks(child.getId());
        if (parentage == ParentageType.BIOLOGICAL && existingParents.stream()
                .filter(r -> r.getParentageType() == ParentageType.BIOLOGICAL).count() >= MAX_BIOLOGICAL_PARENTS) {
            throw ApiException.badRequest(child.getFirstName() + " already has two biological parents recorded");
        }
        if (existingParents.size() >= MAX_PARENT_LINKS) {
            throw ApiException.badRequest(child.getFirstName() + " already has the maximum number of parents recorded");
        }
        if (linked(parent.getId(), child.getId(), RelationshipType.SPOUSE_OF)
                || linked(parent.getId(), child.getId(), RelationshipType.SIBLING_OF)) {
            throw ApiException.badRequest("Spouses or siblings cannot also be parent and child");
        }
        checkBirthOrder(parent, child);
    }

    /** When both birth dates are known, a parent must be born before their child. */
    static void checkBirthOrder(FamilyMember parent, FamilyMember child) {
        checkBirthOrder(parent.getDateOfBirth(), child.getDateOfBirth(), parent.getFirstName(), child.getFirstName());
    }

    private static void checkBirthOrder(LocalDate parentDob, LocalDate childDob, String parentName, String childName) {
        if (parentDob != null && childDob != null && !parentDob.isBefore(childDob)) {
            throw ApiException.badRequest(parentName + " must be born before " + childName + " to be their parent");
        }
    }

    /** A changed birth date must still fit the member's recorded parents and children. */
    public void checkBirthDateChange(FamilyMember member, LocalDate newDateOfBirth) {
        if (newDateOfBirth == null) {
            return;
        }
        for (FamilyRelationship r : relationships.findActiveInvolving(member.getId())) {
            if (r.getType() != RelationshipType.PARENT_OF) {
                continue;
            }
            boolean memberIsParent = r.getMemberAId().equals(member.getId());
            FamilyMember other = members.findById(r.otherEnd(member.getId())).orElse(null);
            if (other == null) {
                continue;
            }
            if (memberIsParent) {
                checkBirthOrder(newDateOfBirth, other.getDateOfBirth(), member.getFirstName(), other.getFirstName());
            } else {
                checkBirthOrder(other.getDateOfBirth(), newDateOfBirth, other.getFirstName(), member.getFirstName());
            }
        }
    }

    // --- spouses / siblings ------------------------------------------------------------------------

    private void checkSameGenerationLink(Proposal p) {
        UUID a = p.a().getId();
        UUID b = p.b().getId();
        if (relationships.isDescendant(a, b) || relationships.isDescendant(b, a)) {
            throw ApiException.badRequest(p.type() == RelationshipType.SPOUSE_OF
                    ? "A parent or grandparent cannot be recorded as their descendant's spouse"
                    : "A parent or grandparent cannot be recorded as their descendant's sibling");
        }
        RelationshipType other = p.type() == RelationshipType.SPOUSE_OF ? RelationshipType.SIBLING_OF : RelationshipType.SPOUSE_OF;
        if (linked(a, b, other)) {
            throw ApiException.badRequest("Two people cannot be recorded as both siblings and spouses");
        }
    }

    private boolean linked(UUID x, UUID y, RelationshipType type) {
        if (type.isSymmetric()) {
            UUID first = UuidOrder.isBefore(x, y) ? x : y;
            UUID second = first.equals(x) ? y : x;
            return relationships.existsByMemberAIdAndMemberBIdAndTypeAndStatus(first, second, type, RelationshipStatus.ACTIVE);
        }
        return relationships.existsByMemberAIdAndMemberBIdAndTypeAndStatus(x, y, type, RelationshipStatus.ACTIVE)
                || relationships.existsByMemberAIdAndMemberBIdAndTypeAndStatus(y, x, type, RelationshipStatus.ACTIVE);
    }
}
