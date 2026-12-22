package com.suvadhari.familyapi.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.familyapi.entity.FamilyInvitation;
import com.suvadhari.familyapi.model.InvitationStatus;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FamilyInvitationRepository extends JpaRepository<FamilyInvitation, UUID> {

    List<FamilyInvitation> findByInvitedUserIdAndStatusOrderByCreatedAtDesc(UUID invitedUserId, InvitationStatus status);

    Optional<FamilyInvitation> findByFamilyMemberIdAndStatus(UUID familyMemberId, InvitationStatus status);

    boolean existsByFamilyGroupIdAndInvitedUserIdAndStatus(UUID familyGroupId, UUID invitedUserId,
                                                           InvitationStatus status);

    List<FamilyInvitation> findByFamilyGroupIdAndStatus(UUID familyGroupId, InvitationStatus status);

    List<FamilyInvitation> findByStatusAndExpiresAtLessThanEqual(InvitationStatus status, Instant now, Limit limit);
}
