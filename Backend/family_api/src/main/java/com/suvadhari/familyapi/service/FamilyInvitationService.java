package com.suvadhari.familyapi.service;

import static com.suvadhari.familyapi.service.FamilyAuditService.details;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.directory.DirectoryProfile;
import com.suvadhari.familyapi.directory.DirectoryUnavailableException;
import com.suvadhari.familyapi.directory.UserDirectory;
import com.suvadhari.familyapi.dto.request.SendInvitationRequest;
import com.suvadhari.familyapi.dto.response.FamilyGroupResponse;
import com.suvadhari.familyapi.dto.response.InvitationResponse;
import com.suvadhari.familyapi.dto.response.PendingInvitationSummary;
import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.entity.FamilyInvitation;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.mapper.FamilyMapper;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.InvitationStatus;
import com.suvadhari.familyapi.model.MemberStatus;
import com.suvadhari.familyapi.notification.FamilyNotification;
import com.suvadhari.familyapi.notification.NotificationOutbox;
import com.suvadhari.familyapi.repository.FamilyGroupRepository;
import com.suvadhari.familyapi.repository.FamilyInvitationRepository;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyAccessService.Access;
import com.suvadhari.familyapi.service.FamilyAuditService.Action;
import com.suvadhari.familyapi.service.FamilyAuditService.Target;

import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consent-based linking. A network can only say "this member is that CHMS user" by inviting the user,
 * identified by their patient ID; the link is made only when that user accepts. Members are never
 * matched to accounts by name or any other weak identifier.
 */
@Service
public class FamilyInvitationService {

    private static final int EXPIRY_BATCH = 500;

    private final FamilyAccessService access;
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final FamilyInvitationRepository invitations;
    private final UserDirectory directory;
    private final FamilyRelationshipDerivationService derivation;
    private final FamilyAuditService audit;
    private final NotificationOutbox notifications;
    private final Clock clock;
    private final Duration ttl;

    public FamilyInvitationService(FamilyAccessService access, FamilyGroupRepository groups,
                                   FamilyMemberRepository members, FamilyInvitationRepository invitations,
                                   UserDirectory directory, FamilyRelationshipDerivationService derivation,
                                   FamilyAuditService audit, NotificationOutbox notifications, Clock clock,
                                   AppProperties properties) {
        this.access = access;
        this.groups = groups;
        this.members = members;
        this.invitations = invitations;
        this.directory = directory;
        this.derivation = derivation;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
        this.ttl = properties.family().invitationTtl();
    }

    // --- sending ---------------------------------------------------------------------------------

    @Transactional
    public PendingInvitationSummary send(CurrentUser caller, SendInvitationRequest request) {
        FamilyMember member = members.findById(request.familyMemberId())
                .filter(FamilyMember::isActive)
                .orElseThrow(() -> ApiException.notFound("Family member not found"));
        Access grant;
        try {
            grant = access.requireEdit(member.getFamilyGroupId(), caller.userId());
        } catch (ApiException e) {
            throw e.getStatus() == HttpStatus.NOT_FOUND ? ApiException.notFound("Family member not found") : e;
        }
        return FamilyMapper.invitationSummary(inviteWithin(grant, caller, member, request.patientId()));
    }

    /** Caller holds edit access (and the network lock). */
    FamilyInvitation inviteWithin(Access grant, CurrentUser caller, FamilyMember member, String rawPatientId) {
        if (member.isRegisteredUser()) {
            throw ApiException.conflict("This family member is already linked to a CHMS account");
        }
        if (invitations.findByFamilyMemberIdAndStatus(member.getId(), InvitationStatus.PENDING).isPresent()) {
            throw ApiException.conflict("An invitation for this family member is already waiting for a reply");
        }
        DirectoryProfile invitee = findPatient(rawPatientId.strip().toUpperCase(Locale.ROOT));
        if (members.findActiveLink(grant.groupId(), invitee.userId()).isPresent()) {
            throw ApiException.conflict("This patient is already a member of this family network");
        }
        if (invitations.existsByFamilyGroupIdAndInvitedUserIdAndStatus(grant.groupId(), invitee.userId(),
                InvitationStatus.PENDING)) {
            throw ApiException.conflict("This patient already has a pending invitation to this family network");
        }
        Instant now = clock.instant();
        FamilyInvitation invitation = invitations.saveAndFlush(new FamilyInvitation(UUID.randomUUID(), grant.groupId(),
                member.getId(), caller.userId(), invitee.userId(), now.plus(ttl)));
        audit.record(grant.groupId(), caller.userId(), Action.INVITATION_SENT, Target.INVITATION, invitation.getId(),
                details("memberId", member.getId(), "invitedUserId", invitee.userId()));
        notifications.notify(new FamilyNotification(invitee.userId(), FamilyNotification.INVITATION_RECEIVED,
                "Family network invitation",
                nameOf(caller.userId(), grant.self()) + " invited you to join “" + grant.group().getFamilyName() + "”"
                        + asTheir(relationToInviter(invitation, member)) + ".",
                "/family-members", FamilyNotification.REFERENCE_INVITATION, invitation.getId().toString()));
        return invitation;
    }

    private DirectoryProfile findPatient(String patientId) {
        try {
            return directory.findByPatientId(patientId)
                    .filter(DirectoryProfile::active)
                    .orElseThrow(() -> ApiException.notFound("No patient was found with that patient ID"));
        } catch (DirectoryUnavailableException e) {
            throw ApiException.unavailable("The patient directory is unavailable right now. Please try again shortly.");
        }
    }

    // --- receiving -------------------------------------------------------------------------------

    /** Open invitations addressed to the caller, with just enough context to decide. */
    @Transactional(readOnly = true)
    public List<InvitationResponse> myInvitations(CurrentUser caller) {
        Instant now = clock.instant();
        List<FamilyInvitation> open = invitations
                .findByInvitedUserIdAndStatusOrderByCreatedAtDesc(caller.userId(), InvitationStatus.PENDING).stream()
                .filter(i -> !i.isExpiredAt(now))
                .toList();
        if (open.isEmpty()) {
            return List.of();
        }
        Map<UUID, DirectoryProfile> inviters = inviterProfiles(open);
        List<InvitationResponse> result = new ArrayList<>();
        for (FamilyInvitation invitation : open) {
            FamilyGroup group = groups.findById(invitation.getFamilyGroupId()).filter(FamilyGroup::isActive).orElse(null);
            FamilyMember slot = members.findById(invitation.getFamilyMemberId()).filter(FamilyMember::isActive).orElse(null);
            if (group == null || slot == null) {
                continue;
            }
            DirectoryProfile inviter = inviters.get(invitation.getInvitedBy());
            result.add(new InvitationResponse(invitation.getId(), group.getId(), group.getFamilyName(), slot.getId(),
                    joinName(slot.getFirstName(), slot.getLastName()),
                    inviter == null ? null : inviter.displayName(),
                    relationToInviter(invitation, slot),
                    invitation.getStatus(), invitation.getCreatedAt(), invitation.getExpiresAt(),
                    invitation.getRespondedAt()));
        }
        return result;
    }

    private Map<UUID, DirectoryProfile> inviterProfiles(List<FamilyInvitation> open) {
        try {
            return directory.findByUserIds(open.stream().map(FamilyInvitation::getInvitedBy).distinct().toList());
        } catch (DirectoryUnavailableException e) {
            return Map.of();
        }
    }

    /** How the invitee would be related to the inviter, e.g. "Father": so the invitee knows what they confirm. */
    private String relationToInviter(FamilyInvitation invitation, FamilyMember slot) {
        return members.findByFamilyGroupIdAndUserIdAndStatus(invitation.getFamilyGroupId(), invitation.getInvitedBy(),
                        MemberStatus.ACTIVE)
                .map(inviterMember -> derivation.relativesOf(invitation.getFamilyGroupId(), inviterMember.getId()).stream()
                        .filter(r -> r.memberId().equals(slot.getId()))
                        .map(DerivedRelative::label)
                        .findFirst().orElse(null))
                .orElse(null);
    }

    /** Links the caller's existing account to the member, as a VIEWER of the network. */
    @Transactional
    public FamilyGroupResponse accept(UUID invitationId, CurrentUser caller) {
        FamilyInvitation invitation = requireOwnOpenInvitation(invitationId, caller);
        FamilyGroup group = groups.lockById(invitation.getFamilyGroupId())
                .filter(FamilyGroup::isActive)
                .orElseThrow(() -> ApiException.conflict("This family network is no longer active"));
        FamilyMember member = members.findById(invitation.getFamilyMemberId())
                .filter(FamilyMember::isActive)
                .orElseThrow(() -> ApiException.conflict("The family member this invitation was for has been removed"));
        if (member.isRegisteredUser()) {
            throw ApiException.conflict("This family member is already linked to a CHMS account");
        }
        if (members.findActiveLink(group.getId(), caller.userId()).isPresent()) {
            throw ApiException.conflict("You are already a member of this family network");
        }

        Instant now = clock.instant();
        member.linkTo(caller.userId(), AccessRole.VIEWER);
        members.saveAndFlush(member); // the unique (network, user) index is the backstop for a race
        invitation.accept(now);
        invitations.save(invitation);
        audit.record(group.getId(), caller.userId(), Action.INVITATION_ACCEPTED, Target.INVITATION, invitation.getId(),
                details("memberId", member.getId()));
        audit.record(group.getId(), caller.userId(), Action.MEMBER_LINKED, Target.MEMBER, member.getId(),
                details("userId", caller.userId(), "invitationId", invitation.getId()));
        String recorded = joinName(member.getFirstName(), member.getLastName());
        String invitee = nameOf(caller.userId(), member);
        notifications.resolve(FamilyNotification.REFERENCE_INVITATION, invitation.getId().toString());
        notifyInviter(invitation, group, FamilyNotification.INVITATION_ACCEPTED, "Invitation accepted",
                invitee + " accepted your invitation to “" + group.getFamilyName() + "”"
                        + (invitee.equalsIgnoreCase(recorded) ? "." : " and is now linked as " + recorded + "."));
        return FamilyMapper.group(group, member.getId(), AccessRole.VIEWER,
                members.countByFamilyGroupIdAndStatus(group.getId(), MemberStatus.ACTIVE));
    }

    @Transactional
    public void reject(UUID invitationId, CurrentUser caller) {
        FamilyInvitation invitation = requireOwnOpenInvitation(invitationId, caller);
        invitation.reject(clock.instant());
        invitations.save(invitation);
        audit.record(invitation.getFamilyGroupId(), caller.userId(), Action.INVITATION_REJECTED, Target.INVITATION,
                invitation.getId(), details("memberId", invitation.getFamilyMemberId()));
        notifications.resolve(FamilyNotification.REFERENCE_INVITATION, invitation.getId().toString());
        // The inviter learns the invitation for the person they recorded was declined; the account holder's
        // own name is not revealed to them.
        groups.findById(invitation.getFamilyGroupId()).ifPresent(group -> notifyInviter(invitation, group,
                FamilyNotification.INVITATION_DECLINED, "Invitation declined",
                "Your invitation for " + recordedName(invitation) + " in “" + group.getFamilyName()
                        + "” was declined. They stay unlinked in the family network."));
    }

    /** Only the invitee may answer; to anyone else the invitation does not exist. */
    private FamilyInvitation requireOwnOpenInvitation(UUID invitationId, CurrentUser caller) {
        FamilyInvitation invitation = invitations.findById(invitationId)
                .filter(i -> i.getInvitedUserId().equals(caller.userId()))
                .orElseThrow(() -> ApiException.notFound("Invitation not found"));
        if (!invitation.isPending()) {
            throw ApiException.conflict("This invitation has already been answered or withdrawn");
        }
        if (invitation.isExpiredAt(clock.instant())) {
            throw ApiException.conflict("This invitation has expired. Ask your family member to send a new one.");
        }
        return invitation;
    }

    // --- withdrawing and expiry --------------------------------------------------------------------

    @Transactional
    public void cancel(UUID invitationId, CurrentUser caller) {
        FamilyInvitation invitation = invitations.findById(invitationId)
                .orElseThrow(() -> ApiException.notFound("Invitation not found"));
        try {
            access.requireEdit(invitation.getFamilyGroupId(), caller.userId());
        } catch (ApiException e) {
            throw e.getStatus() == HttpStatus.NOT_FOUND ? ApiException.notFound("Invitation not found") : e;
        }
        if (!invitation.isPending()) {
            throw ApiException.conflict("This invitation has already been answered or withdrawn");
        }
        close(invitation, caller.userId(), "WITHDRAWN");
    }

    /** When a member is removed: their open invitation is withdrawn. */
    void cancelPendingForMember(UUID memberId, UUID actorUserId) {
        invitations.findByFamilyMemberIdAndStatus(memberId, InvitationStatus.PENDING)
                .ifPresent(i -> close(i, actorUserId, "MEMBER_REMOVED"));
    }

    /** When a network is archived: every open invitation is withdrawn. */
    void cancelPendingForGroup(UUID groupId, UUID actorUserId) {
        invitations.findByFamilyGroupIdAndStatus(groupId, InvitationStatus.PENDING)
                .forEach(i -> close(i, actorUserId, "GROUP_ARCHIVED"));
    }

    private void close(FamilyInvitation invitation, UUID actorUserId, String reason) {
        invitation.cancel(clock.instant());
        invitations.save(invitation);
        audit.record(invitation.getFamilyGroupId(), actorUserId, Action.INVITATION_CANCELLED, Target.INVITATION,
                invitation.getId(), details("memberId", invitation.getFamilyMemberId(), "reason", reason));
        // The invitee's "you were invited" notification no longer needs an answer.
        notifications.resolve(FamilyNotification.REFERENCE_INVITATION, invitation.getId().toString());
    }

    /** Marks overdue invitations EXPIRED, in batches. Returns how many were expired. */
    @Transactional
    public int expireOverdue() {
        Instant now = clock.instant();
        List<FamilyInvitation> overdue = invitations.findByStatusAndExpiresAtLessThanEqual(InvitationStatus.PENDING,
                now, Limit.of(EXPIRY_BATCH));
        for (FamilyInvitation invitation : overdue) {
            invitation.expire(now);
            audit.record(invitation.getFamilyGroupId(), null, Action.INVITATION_EXPIRED, Target.INVITATION,
                    invitation.getId(), details("memberId", invitation.getFamilyMemberId()));
            notifications.resolve(FamilyNotification.REFERENCE_INVITATION, invitation.getId().toString());
            groups.findById(invitation.getFamilyGroupId()).filter(FamilyGroup::isActive).ifPresent(group ->
                    notifyInviter(invitation, group, FamilyNotification.INVITATION_EXPIRED, "Invitation expired",
                            "Your invitation for " + recordedName(invitation) + " in “" + group.getFamilyName()
                                    + "” expired without a reply. You can send a new one from the family network."));
        }
        invitations.saveAll(overdue);
        return overdue.size();
    }

    /** Pending invitations of a network, by member id (for editors' member lists). */
    Map<UUID, FamilyInvitation> pendingByMember(UUID groupId) {
        Instant now = clock.instant();
        Map<UUID, FamilyInvitation> byMember = new java.util.HashMap<>();
        invitations.findByFamilyGroupIdAndStatus(groupId, InvitationStatus.PENDING).stream()
                .filter(i -> !i.isExpiredAt(now))
                .forEach(i -> byMember.put(i.getFamilyMemberId(), i));
        return byMember;
    }

    // --- notifications ---------------------------------------------------------------------------

    /** Tells whoever sent the invitation what happened to it. Points them at that family network. */
    private void notifyInviter(FamilyInvitation invitation, FamilyGroup group, String type, String title, String body) {
        notifications.notify(new FamilyNotification(invitation.getInvitedBy(), type, title, body,
                "/family-members?group=" + group.getId(), "FAMILY_GROUP", group.getId().toString()));
    }

    /** The account's name from the patient directory; the name recorded in the network if it is unavailable. */
    private String nameOf(UUID userId, FamilyMember recorded) {
        try {
            DirectoryProfile profile = directory.findByUserIds(List.of(userId)).get(userId);
            if (profile != null) {
                return profile.displayName();
            }
        } catch (DirectoryUnavailableException e) {
            // fall back to the recorded name
        }
        return joinName(recorded.getFirstName(), recorded.getLastName());
    }

    private String recordedName(FamilyInvitation invitation) {
        return members.findById(invitation.getFamilyMemberId())
                .map(m -> joinName(m.getFirstName(), m.getLastName()))
                .orElse("a family member");
    }

    /** " as their father" for the label "Father"; nothing if the relation is not known. */
    private static String asTheir(String relationLabel) {
        return relationLabel == null ? "" : " as their " + relationLabel.toLowerCase(Locale.ROOT);
    }

    private static String joinName(String first, String last) {
        return Objects.requireNonNullElse(last, "").isBlank() ? first : first + " " + last;
    }
}
