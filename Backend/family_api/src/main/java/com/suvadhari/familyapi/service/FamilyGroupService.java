package com.suvadhari.familyapi.service;

import static com.suvadhari.familyapi.service.FamilyAuditService.details;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.common.util.Text;
import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.directory.DirectoryProfile;
import com.suvadhari.familyapi.directory.DirectoryUnavailableException;
import com.suvadhari.familyapi.directory.UserDirectory;
import com.suvadhari.familyapi.dto.request.CreateFamilyGroupRequest;
import com.suvadhari.familyapi.dto.request.UpdateFamilyGroupRequest;
import com.suvadhari.familyapi.dto.response.FamilyGroupResponse;
import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.mapper.FamilyMapper;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.MemberStatus;
import com.suvadhari.familyapi.notification.FamilyNotification;
import com.suvadhari.familyapi.notification.NotificationOutbox;
import com.suvadhari.familyapi.repository.FamilyGroupRepository;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyAccessService.Access;
import com.suvadhari.familyapi.service.FamilyAuditService.Action;
import com.suvadhari.familyapi.service.FamilyAuditService.Target;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Family networks: create (the creator becomes its OWNER member), list, rename, archive, delete. */
@Service
public class FamilyGroupService {

    private static final Logger log = LoggerFactory.getLogger(FamilyGroupService.class);

    private final FamilyAccessService access;
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final FamilyInvitationService invitations;
    private final UserDirectory directory;
    private final FamilyAuditService audit;
    private final NotificationOutbox notifications;
    private final MemberProfileService profiles;
    private final Clock clock;
    private final int maxOwnedGroups;

    public FamilyGroupService(FamilyAccessService access, FamilyGroupRepository groups, FamilyMemberRepository members,
                              FamilyInvitationService invitations, UserDirectory directory, FamilyAuditService audit,
                              NotificationOutbox notifications, MemberProfileService profiles,
                              Clock clock, AppProperties properties) {
        this.access = access;
        this.groups = groups;
        this.members = members;
        this.invitations = invitations;
        this.directory = directory;
        this.audit = audit;
        this.notifications = notifications;
        this.profiles = profiles;
        this.clock = clock;
        this.maxOwnedGroups = properties.family().maxOwnedGroupsPerUser();
    }

    @Transactional
    public FamilyGroupResponse create(CurrentUser caller, CreateFamilyGroupRequest request) {
        if (groups.countOwnedActive(caller.userId()) >= maxOwnedGroups) {
            throw ApiException.conflict("You can own at most " + maxOwnedGroups + " family networks");
        }
        FamilyGroup group = groups.saveAndFlush(new FamilyGroup(UUID.randomUUID(), request.familyName().strip(),
                Text.trimToNull(request.description())));

        // The creator's own record: linked to their account (they are the one acting, so no invitation).
        String[] name = ownName(caller);
        FamilyMember owner = members.saveAndFlush(
                FamilyMember.owner(UUID.randomUUID(), group.getId(), caller.userId(), name[0], name[1]));

        audit.record(group.getId(), caller.userId(), Action.GROUP_CREATED, Target.GROUP, group.getId(),
                details("ownerMemberId", owner.getId()));
        return FamilyMapper.group(group, owner.getId(), AccessRole.OWNER, 1);
    }

    /** The caller's name from their account; if the directory is unreachable, their username. */
    private String[] ownName(CurrentUser caller) {
        try {
            DirectoryProfile profile = directory.findByUserIds(List.of(caller.userId())).get(caller.userId());
            if (profile != null) {
                return new String[] {profile.firstName(), profile.lastName()};
            }
        } catch (DirectoryUnavailableException e) {
            log.warn("Directory unavailable when creating a family network; using the username");
        }
        return new String[] {caller.username() == null ? "Me" : caller.username(), null};
    }

    @Transactional(readOnly = true)
    public List<FamilyGroupResponse> listAccessible(CurrentUser caller) {
        return groups.findMemberships(caller.userId()).stream()
                .map(m -> FamilyMapper.group(m.group(), m.memberId(), m.accessRole(),
                        members.countByFamilyGroupIdAndStatus(m.group().getId(), MemberStatus.ACTIVE)))
                .toList();
    }

    @Transactional(readOnly = true)
    public FamilyGroupResponse get(UUID groupId, CurrentUser caller) {
        return toResponse(access.requireView(groupId, caller.userId()));
    }

    @Transactional
    public FamilyGroupResponse update(UUID groupId, CurrentUser caller, UpdateFamilyGroupRequest request) {
        Access grant = access.requireEdit(groupId, caller.userId());
        grant.group().rename(request.familyName().strip(), Text.trimToNull(request.description()));
        groups.saveAndFlush(grant.group());
        audit.record(groupId, caller.userId(), Action.GROUP_UPDATED, Target.GROUP, groupId, Map.of());
        return toResponse(grant);
    }

    /** Archives (never deletes) the network: read-only for its owner, hidden from everyone else. */
    @Transactional
    public FamilyGroupResponse archive(UUID groupId, CurrentUser caller) {
        Access grant = access.requireOwner(groupId, caller.userId());
        invitations.cancelPendingForGroup(groupId, caller.userId());
        grant.group().archive(clock.instant());
        groups.saveAndFlush(grant.group());
        audit.record(groupId, caller.userId(), Action.GROUP_ARCHIVED, Target.GROUP, groupId, Map.of());
        return toResponse(grant);
    }

    /**
     * Deletes the network (owner only, active or archived). It disappears for everyone; its rows are
     * kept for the audit history. Open invitations are withdrawn and the linked members are told.
     * No CHMS account or patient record is touched.
     */
    @Transactional
    public void delete(UUID groupId, CurrentUser caller) {
        Access grant = access.requireOwnerAnyState(groupId, caller.userId());
        FamilyGroup group = grant.group();
        invitations.cancelPendingForGroup(groupId, caller.userId());
        List<UUID> linkedMembers = members.findActiveByGroup(groupId).stream()
                .map(FamilyMember::getUserId)
                .filter(userId -> userId != null && !userId.equals(caller.userId()))
                .toList();
        group.delete(clock.instant());
        groups.saveAndFlush(group);
        audit.record(groupId, caller.userId(), Action.GROUP_DELETED, Target.GROUP, groupId,
                details("membersNotified", linkedMembers.size()));
        String owner = profiles.resolve(grant.self()).displayName();
        for (UUID userId : linkedMembers) {
            notifications.notify(new FamilyNotification(userId, FamilyNotification.NETWORK_DELETED,
                    "Family network deleted",
                    owner + " deleted the family network “" + group.getFamilyName()
                            + "”. Your CHMS account and medical records are not affected.",
                    "/family-members", "FAMILY_GROUP", groupId.toString()));
        }
    }

    private FamilyGroupResponse toResponse(Access grant) {
        return FamilyMapper.group(grant.group(), grant.self().getId(), grant.role(),
                members.countByFamilyGroupIdAndStatus(grant.groupId(), MemberStatus.ACTIVE));
    }
}
