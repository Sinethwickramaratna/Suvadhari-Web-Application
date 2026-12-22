package com.suvadhari.familyapi.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.model.MemberStatus;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FamilyMemberRepository extends JpaRepository<FamilyMember, UUID> {

    List<FamilyMember> findByFamilyGroupIdAndStatusOrderByCreatedAtAsc(UUID familyGroupId, MemberStatus status);

    default List<FamilyMember> findActiveByGroup(UUID familyGroupId) {
        return findByFamilyGroupIdAndStatusOrderByCreatedAtAsc(familyGroupId, MemberStatus.ACTIVE);
    }

    Optional<FamilyMember> findByFamilyGroupIdAndUserIdAndStatus(UUID familyGroupId, UUID userId, MemberStatus status);

    /** The caller's own record in a network: the basis of every authorization decision. */
    default Optional<FamilyMember> findActiveLink(UUID familyGroupId, UUID userId) {
        return findByFamilyGroupIdAndUserIdAndStatus(familyGroupId, userId, MemberStatus.ACTIVE);
    }

    long countByFamilyGroupIdAndStatus(UUID familyGroupId, MemberStatus status);

    /** Every network a user is linked into (internal hereditary lookups). */
    List<FamilyMember> findByUserIdAndStatus(UUID userId, MemberStatus status);
}
