package com.suvadhari.familyapi.service;

import static com.suvadhari.familyapi.service.FamilyAuditService.details;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.common.util.Text;
import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.dto.request.AddFamilyMemberRequest;
import com.suvadhari.familyapi.dto.request.UpdateFamilyMemberRequest;
import com.suvadhari.familyapi.dto.response.AddFamilyMemberResponse;
import com.suvadhari.familyapi.dto.response.FamilyMemberResponse;
import com.suvadhari.familyapi.dto.response.MessageResponse;
import com.suvadhari.familyapi.dto.response.RelationshipResponse;
import com.suvadhari.familyapi.entity.FamilyInvitation;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.mapper.FamilyMapper;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.notification.FamilyNotification;
import com.suvadhari.familyapi.notification.NotificationOutbox;
import com.suvadhari.familyapi.model.FamilyRelation;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.MemberStatus;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.repository.FamilyRelationshipRepository;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyAccessService.Access;
import com.suvadhari.familyapi.service.FamilyAuditService.Action;
import com.suvadhari.familyapi.service.FamilyAuditService.Target;
import com.suvadhari.familyapi.validation.RelationshipRules;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Members of a network. Adding a relative never creates an account or a patient record: relatives
 * without an account are stored here by name only; an existing account is linked only through an
 * accepted invitation.
 */
@Service
public class FamilyMemberService {

    private final FamilyAccessService access;
    private final FamilyMemberRepository members;
    private final FamilyRelationshipRepository relationships;
    private final FamilyRelationshipService relationshipService;
    private final FamilyInvitationService invitationService;
    private final MemberProfileService profiles;
    private final RelationshipRules rules;
    private final FamilyAuditService audit;
    private final NotificationOutbox notifications;
    private final Clock clock;
    private final int maxMembers;

    public FamilyMemberService(FamilyAccessService access, FamilyMemberRepository members,
                               FamilyRelationshipRepository relationships, FamilyRelationshipService relationshipService,
                               FamilyInvitationService invitationService, MemberProfileService profiles,
                               RelationshipRules rules, FamilyAuditService audit, NotificationOutbox notifications,
                               Clock clock, AppProperties properties) {
        this.access = access;
        this.members = members;
        this.relationships = relationships;
        this.relationshipService = relationshipService;
        this.invitationService = invitationService;
        this.profiles = profiles;
        this.rules = rules;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
        this.maxMembers = properties.family().maxMembersPerGroup();
    }

    // --- add -------------------------------------------------------------------------------------

    /**
     * Adds a relative and, when a relation is given, connects them in the same transaction
     * ("the new person is the FATHER of member X"). Either everything is stored or nothing is.
     */
    @Transactional
    public AddFamilyMemberResponse add(UUID groupId, CurrentUser caller, AddFamilyMemberRequest request) {
        Access grant = access.requireEdit(groupId, caller.userId());
        if (members.countByFamilyGroupIdAndStatus(groupId, MemberStatus.ACTIVE) >= maxMembers) {
            throw ApiException.conflict("This family network has reached its limit of " + maxMembers + " members");
        }
        validateRelationFields(request);
        FamilyRelation relation = request.relation();
        FamilyMember anchor = relation == null ? null
                : relationshipService.requireMemberIn(groupId, request.relativeOfMemberId());
        Gender gender = request.gender() != null ? request.gender() : relation == null ? null : relation.impliedGender();

        FamilyMember member = members.saveAndFlush(FamilyMember.unlinked(UUID.randomUUID(), groupId,
                request.firstName().strip(), Text.trimToNull(request.lastName()), request.dateOfBirth(), gender));
        audit.record(groupId, caller.userId(), Action.MEMBER_ADDED, Target.MEMBER, member.getId(),
                details("relation", relation, "relativeOfMemberId", anchor == null ? null : anchor.getId()));

        List<FamilyRelationship> created = anchor == null ? List.of() : connect(grant, caller, member, anchor, request);
        FamilyInvitation invitation = request.invitePatientId() == null ? null
                : invitationService.inviteWithin(grant, caller, member, request.invitePatientId());

        Map<UUID, MemberProfile> resolved = profiles.resolve(anchor == null ? List.of(member) : List.of(member, anchor));
        List<RelationshipResponse> createdResponses = created.stream()
                .map(r -> FamilyMapper.relationship(r, profileOrSelf(resolved, r.getMemberAId())))
                .toList();
        return new AddFamilyMemberResponse(
                FamilyMapper.member(member, resolved.get(member.getId()), caller.userId(), true, invitation),
                createdResponses,
                invitation == null ? null : FamilyMapper.invitationSummary(invitation));
    }

    private Gender profileOrSelf(Map<UUID, MemberProfile> resolved, UUID memberId) {
        MemberProfile p = resolved.get(memberId);
        if (p != null) {
            return p.gender();
        }
        return members.findById(memberId).map(FamilyMember::getGender).orElse(null);
    }

    private List<FamilyRelationship> connect(Access grant, CurrentUser caller, FamilyMember member, FamilyMember anchor,
                                             AddFamilyMemberRequest request) {
        FamilyRelation relation = request.relation();
        ParentageType parentage = request.parentageType();
        UUID actor = caller.userId();
        List<FamilyRelationship> created = new ArrayList<>();
        switch (relation.type()) {
            case PARENT_OF -> {
                if (relation.relativeIsMemberA()) {
                    created.add(relationshipService.createWithin(grant, actor, member, anchor,
                            RelationshipType.PARENT_OF, parentage, null, null, null));
                } else {
                    created.add(relationshipService.createWithin(grant, actor, anchor, member,
                            RelationshipType.PARENT_OF, parentage, null, null, null));
                    if (request.coParentMemberId() != null) {
                        FamilyMember coParent = relationshipService.requireMemberIn(grant.groupId(), request.coParentMemberId());
                        created.add(relationshipService.createWithin(grant, actor, coParent, member,
                                RelationshipType.PARENT_OF, parentage, null, null, null));
                    }
                }
            }
            case SPOUSE_OF -> created.add(relationshipService.createWithin(grant, actor, member, anchor,
                    RelationshipType.SPOUSE_OF, null, UnionStatus.CURRENT, null, null));
            case SIBLING_OF -> {
                if (request.sharesParents()) {
                    // Connect to the anchor's recorded biological parents; siblinghood is then derived.
                    List<FamilyRelationship> parents = relationships.findActiveParentLinks(anchor.getId()).stream()
                            .filter(r -> r.getParentageType() == ParentageType.BIOLOGICAL)
                            .toList();
                    if (parents.isEmpty()) {
                        throw ApiException.badRequest("No biological parents are recorded for " + anchor.getFirstName()
                                + ". Add the sibling without \"same parents\", or add the parents first.");
                    }
                    for (FamilyRelationship parentLink : parents) {
                        FamilyMember parent = relationshipService.requireMemberIn(grant.groupId(), parentLink.getMemberAId());
                        created.add(relationshipService.createWithin(grant, actor, parent, member,
                                RelationshipType.PARENT_OF, ParentageType.BIOLOGICAL, null, null, null));
                    }
                } else {
                    created.add(relationshipService.createWithin(grant, actor, member, anchor,
                            RelationshipType.SIBLING_OF, parentage, null, null, null));
                }
            }
        }
        return created;
    }

    /** The optional "connect in the same step" fields must be consistent with each other. */
    private static void validateRelationFields(AddFamilyMemberRequest request) {
        FamilyRelation relation = request.relation();
        if ((relation == null) != (request.relativeOfMemberId() == null)) {
            throw ApiException.badRequest("Choose both the relationship and the family member it is relative to");
        }
        if (relation == null) {
            if (request.parentageType() != null || request.sharesParents() || request.coParentMemberId() != null) {
                throw ApiException.badRequest("Parentage and parents can only be given together with a relationship");
            }
            return;
        }
        FamilyRelationshipService.requireGenderFits(relation, request.gender(), request.firstName());
        switch (relation.type()) {
            case PARENT_OF -> {
                if (request.parentageType() == null) {
                    throw ApiException.badRequest(
                            "Please say whether this is a biological, adoptive, step or legal guardian relationship");
                }
            }
            case SPOUSE_OF -> {
                if (request.parentageType() != null) {
                    throw ApiException.badRequest("Parentage does not apply to a marriage");
                }
            }
            case SIBLING_OF -> {
                if (request.sharesParents() && request.parentageType() != null
                        && request.parentageType() != ParentageType.BIOLOGICAL) {
                    throw ApiException.badRequest("\"Same parents\" links the sibling to the biological parents; "
                            + "for adoptive or step siblings, leave it unticked");
                }
            }
        }
        if (request.sharesParents() && !relation.isSibling()) {
            throw ApiException.badRequest("\"Same parents\" only applies when adding a brother or sister");
        }
        if (request.coParentMemberId() != null && !relation.isChild()) {
            throw ApiException.badRequest("The other parent only applies when adding a son or daughter");
        }
        if (request.coParentMemberId() != null && request.coParentMemberId().equals(request.relativeOfMemberId())) {
            throw ApiException.badRequest("The other parent must be a different person");
        }
    }

    // --- read ------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<FamilyMemberResponse> list(UUID groupId, CurrentUser caller) {
        Access grant = access.requireView(groupId, caller.userId());
        List<FamilyMember> active = members.findActiveByGroup(groupId);
        Map<UUID, MemberProfile> resolved = profiles.resolve(active);
        Map<UUID, FamilyInvitation> pending = grant.canEdit() ? invitationService.pendingByMember(groupId) : Map.of();
        return active.stream()
                .map(m -> FamilyMapper.member(m, resolved.get(m.getId()), caller.userId(), grant.canEdit(),
                        pending.get(m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public FamilyMemberResponse get(UUID memberId, CurrentUser caller) {
        FamilyMember member = access.requireVisibleMember(memberId, caller.userId());
        Access grant = access.requireView(member.getFamilyGroupId(), caller.userId());
        FamilyInvitation pending = grant.canEdit()
                ? invitationService.pendingByMember(member.getFamilyGroupId()).get(memberId) : null;
        return FamilyMapper.member(member, profiles.resolve(member), caller.userId(), grant.canEdit(), pending);
    }

    // --- update ----------------------------------------------------------------------------------

    @Transactional
    public FamilyMemberResponse update(UUID memberId, CurrentUser caller, UpdateFamilyMemberRequest request) {
        FamilyMember member = requireActiveMember(memberId);
        Access grant = requireEditOrNotFound(member.getFamilyGroupId(), caller);

        if (request.changesProfile()) {
            if (member.isRegisteredUser()) {
                throw ApiException.badRequest(
                        "This person's details come from their own CHMS account and cannot be changed here");
            }
            String firstName = request.firstName() != null ? request.firstName().strip() : member.getFirstName();
            if (firstName.isEmpty()) {
                throw ApiException.badRequest("First name is required");
            }
            String lastName = request.lastName() != null ? Text.trimToNull(request.lastName()) : member.getLastName();
            LocalDate dateOfBirth = request.dateOfBirth() != null ? request.dateOfBirth() : member.getDateOfBirth();
            Gender gender = request.gender() != null ? request.gender() : member.getGender();
            if (!Objects.equals(dateOfBirth, member.getDateOfBirth())) {
                rules.checkBirthDateChange(member, dateOfBirth);
            }
            member.updateProfile(firstName, lastName, dateOfBirth, gender);
            audit.record(grant.groupId(), caller.userId(), Action.MEMBER_UPDATED, Target.MEMBER, member.getId(), Map.of());
        }

        if (request.accessRole() != null && request.accessRole() != member.getAccessRole()) {
            changeAccessRole(grant, caller, member, request.accessRole());
        }
        members.saveAndFlush(member);
        return FamilyMapper.member(member, profiles.resolve(member), caller.userId(), true,
                invitationService.pendingByMember(grant.groupId()).get(memberId));
    }

    private void changeAccessRole(Access grant, CurrentUser caller, FamilyMember member, AccessRole newRole) {
        if (!grant.isOwner()) {
            throw ApiException.forbidden("Only the network's owner can change who may edit it");
        }
        if (!member.isRegisteredUser()) {
            throw ApiException.badRequest("Only members linked to a CHMS account can be given access");
        }
        if (member.getAccessRole() == AccessRole.OWNER || newRole == AccessRole.OWNER || newRole == AccessRole.NONE) {
            throw ApiException.badRequest("Access can be set to MANAGER or VIEWER");
        }
        AccessRole previous = member.getAccessRole();
        member.changeAccessRole(newRole);
        audit.record(grant.groupId(), caller.userId(), Action.MEMBER_ACCESS_CHANGED, Target.MEMBER, member.getId(),
                details("from", previous, "to", newRole));
    }

    // --- remove ----------------------------------------------------------------------------------

    /**
     * Editors remove a member: the member and its connections are marked REMOVED, its open invitation
     * withdrawn. A linked user removing their own record instead leaves: their account is unlinked and
     * the person stays in the family's tree. Accounts are never touched.
     */
    @Transactional
    public MessageResponse remove(UUID memberId, CurrentUser caller) {
        FamilyMember member = requireActiveMember(memberId);
        Access grant;
        try {
            grant = access.requireViewLocked(member.getFamilyGroupId(), caller.userId());
        } catch (ApiException e) {
            throw e.getStatus() == HttpStatus.NOT_FOUND ? ApiException.notFound("Family member not found") : e;
        }

        if (member.isLinkedTo(caller.userId())) {
            if (grant.isOwner()) {
                throw ApiException.badRequest("As the owner you cannot leave your own family network. Archive it instead.");
            }
            member.unlink();
            members.save(member);
            audit.record(grant.groupId(), caller.userId(), Action.MEMBER_LEFT, Target.MEMBER, member.getId(), Map.of());
            return new MessageResponse("You have left the family network");
        }

        if (!grant.group().isActive()) {
            throw ApiException.conflict("This family network is archived and can no longer be changed");
        }
        if (!grant.role().canEdit()) {
            throw ApiException.forbidden("Only the network's owner or managers can change it");
        }
        if (member.getAccessRole() == AccessRole.OWNER) {
            throw ApiException.badRequest("The network's owner cannot be removed");
        }
        if (member.getAccessRole() == AccessRole.MANAGER && !grant.isOwner()) {
            throw ApiException.forbidden("Only the network's owner can remove a manager");
        }

        UUID removedUserId = member.getUserId(); // removing unlinks the account
        List<FamilyRelationship> connections = relationships.findActiveInvolving(memberId);
        connections.forEach(r -> relationshipService.removeWithin(grant, caller.userId(), r, "MEMBER_REMOVED"));
        invitationService.cancelPendingForMember(memberId, caller.userId());
        member.remove(clock.instant());
        members.save(member);
        audit.record(grant.groupId(), caller.userId(), Action.MEMBER_REMOVED, Target.MEMBER, member.getId(),
                details("relationshipsRemoved", connections.size()));
        if (removedUserId != null) {
            // A linked account was taken out of the network: tell that person. Their CHMS account is untouched.
            notifications.notify(new FamilyNotification(removedUserId, FamilyNotification.MEMBER_REMOVED,
                    "Removed from a family network",
                    profiles.resolve(grant.self()).displayName() + " removed you from the family network “"
                            + grant.group().getFamilyName() + "”. Your CHMS account and medical records are not affected.",
                    "/family-members", "FAMILY_GROUP", grant.groupId().toString()));
        }
        return new MessageResponse("Family member removed");
    }

    private FamilyMember requireActiveMember(UUID memberId) {
        return members.findById(memberId)
                .filter(FamilyMember::isActive)
                .orElseThrow(() -> ApiException.notFound("Family member not found"));
    }

    private Access requireEditOrNotFound(UUID groupId, CurrentUser caller) {
        try {
            return access.requireEdit(groupId, caller.userId());
        } catch (ApiException e) {
            throw e.getStatus() == HttpStatus.NOT_FOUND ? ApiException.notFound("Family member not found") : e;
        }
    }
}
