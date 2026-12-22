package com.suvadhari.familyapi.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.familyapi.common.util.UuidOrder;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipStatus;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * One stored connection between two members of the same network.
 * <ul>
 *   <li>PARENT_OF: memberA = parent, memberB = child; {@code parentageType} required.</li>
 *   <li>SPOUSE_OF / SIBLING_OF: symmetric, stored once in canonical order (memberA &lt; memberB).</li>
 * </ul>
 */
@Entity
@Table(name = "family_relationships")
public class FamilyRelationship extends AuditedEntity {

    @Column(name = "family_group_id", nullable = false, updatable = false)
    private UUID familyGroupId;

    @Column(name = "member_a_id", nullable = false, updatable = false)
    private UUID memberAId;

    @Column(name = "member_b_id", nullable = false, updatable = false)
    private UUID memberBId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship_type", nullable = false, length = 20, updatable = false)
    private RelationshipType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "parentage_type", length = 20)
    private ParentageType parentageType;

    @Enumerated(EnumType.STRING)
    @Column(name = "union_status", length = 20)
    private UnionStatus unionStatus;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RelationshipStatus status = RelationshipStatus.ACTIVE;

    @Column(name = "removed_at")
    private Instant removedAt;

    protected FamilyRelationship() {
    }

    /**
     * @param memberAId for PARENT_OF the parent; for symmetric types either member (re-ordered here)
     * @param memberBId for PARENT_OF the child
     */
    public FamilyRelationship(UUID id, UUID familyGroupId, UUID memberAId, UUID memberBId, RelationshipType type,
                              ParentageType parentageType, UnionStatus unionStatus,
                              LocalDate effectiveFrom, LocalDate effectiveTo) {
        super(id);
        this.familyGroupId = familyGroupId;
        boolean swap = type.isSymmetric() && UuidOrder.isBefore(memberBId, memberAId);
        this.memberAId = swap ? memberBId : memberAId;
        this.memberBId = swap ? memberAId : memberBId;
        this.type = type;
        this.parentageType = parentageType;
        this.unionStatus = type == RelationshipType.SPOUSE_OF && unionStatus == null ? UnionStatus.CURRENT : unionStatus;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
    }

    public boolean isActive() {
        return status == RelationshipStatus.ACTIVE;
    }

    public boolean involves(UUID memberId) {
        return memberAId.equals(memberId) || memberBId.equals(memberId);
    }

    /** The member at the other end from {@code memberId}. */
    public UUID otherEnd(UUID memberId) {
        return memberAId.equals(memberId) ? memberBId : memberAId;
    }

    public void remove(Instant at) {
        this.status = RelationshipStatus.REMOVED;
        this.removedAt = at;
    }

    public UUID getFamilyGroupId() {
        return familyGroupId;
    }

    public UUID getMemberAId() {
        return memberAId;
    }

    public UUID getMemberBId() {
        return memberBId;
    }

    public RelationshipType getType() {
        return type;
    }

    public ParentageType getParentageType() {
        return parentageType;
    }

    public UnionStatus getUnionStatus() {
        return unionStatus;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public LocalDate getEffectiveTo() {
        return effectiveTo;
    }

    public RelationshipStatus getStatus() {
        return status;
    }

    public Instant getRemovedAt() {
        return removedAt;
    }
}
