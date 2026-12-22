package com.suvadhari.familyapi.repository;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.model.RelationshipStatus;
import com.suvadhari.familyapi.model.RelationshipType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FamilyRelationshipRepository extends JpaRepository<FamilyRelationship, UUID> {

    /** One network's whole graph in one indexed read (ix_family_relationships_group). */
    List<FamilyRelationship> findByFamilyGroupIdAndStatus(UUID familyGroupId, RelationshipStatus status);

    default List<FamilyRelationship> findActiveByGroup(UUID familyGroupId) {
        return findByFamilyGroupIdAndStatus(familyGroupId, RelationshipStatus.ACTIVE);
    }

    @Query("""
            select r from FamilyRelationship r
             where r.status = :status and (r.memberAId = :memberId or r.memberBId = :memberId)
            """)
    List<FamilyRelationship> findInvolving(@Param("memberId") UUID memberId, @Param("status") RelationshipStatus status);

    default List<FamilyRelationship> findActiveInvolving(UUID memberId) {
        return findInvolving(memberId, RelationshipStatus.ACTIVE);
    }

    boolean existsByMemberAIdAndMemberBIdAndTypeAndStatus(UUID memberAId, UUID memberBId, RelationshipType type,
                                                          RelationshipStatus status);

    /** The recorded parents of a child (ix_family_relationships_member_b). */
    List<FamilyRelationship> findByMemberBIdAndTypeAndStatus(UUID memberBId, RelationshipType type,
                                                             RelationshipStatus status);

    default List<FamilyRelationship> findActiveParentLinks(UUID childId) {
        return findByMemberBIdAndTypeAndStatus(childId, RelationshipType.PARENT_OF, RelationshipStatus.ACTIVE);
    }

    /**
     * True if {@code candidateId} is a descendant of {@code ancestorId} through live PARENT_OF links of
     * any parentage type. Recursive CTE: walks down an unbounded number of generations; UNION (not
     * UNION ALL) drops already-seen members, so the walk ends even on malformed data.
     */
    @Query(value = """
            WITH RECURSIVE descendants(member_id) AS (
                SELECT r.member_b_id
                  FROM family_relationships r
                 WHERE r.member_a_id = :ancestorId
                   AND r.relationship_type = 'PARENT_OF'
                   AND r.status = 'ACTIVE'
                UNION
                SELECT r.member_b_id
                  FROM family_relationships r
                  JOIN descendants d ON r.member_a_id = d.member_id
                 WHERE r.relationship_type = 'PARENT_OF'
                   AND r.status = 'ACTIVE'
            )
            SELECT EXISTS (SELECT 1 FROM descendants WHERE member_id = :candidateId)
            """, nativeQuery = true)
    boolean isDescendant(@Param("ancestorId") UUID ancestorId, @Param("candidateId") UUID candidateId);
}
