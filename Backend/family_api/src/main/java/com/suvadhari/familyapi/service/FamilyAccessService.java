package com.suvadhari.familyapi.service;

import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.repository.FamilyGroupRepository;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;

import org.springframework.stereotype.Service;

/**
 * The authorization check behind every family operation. Access comes only from the caller's own
 * linked member record in that network (its {@link AccessRole}); the platform role (PATIENT) merely
 * lets a caller reach the API. Access to a network is about relationship information only and is
 * never a basis for reading anyone's medical records.
 *
 * <p>Callers without access get 404, so the existence of other people's networks is not revealed.
 */
@Service
public class FamilyAccessService {

    static final String NOT_FOUND = "Family network not found";

    /** The network and the caller's own member record in it. */
    public record Access(FamilyGroup group, FamilyMember self) {

        public UUID groupId() {
            return group.getId();
        }

        public AccessRole role() {
            return self.getAccessRole();
        }

        public boolean canEdit() {
            return group.isActive() && self.getAccessRole().canEdit();
        }

        public boolean isOwner() {
            return self.getAccessRole() == AccessRole.OWNER;
        }
    }

    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;

    public FamilyAccessService(FamilyGroupRepository groups, FamilyMemberRepository members) {
        this.groups = groups;
        this.members = members;
    }

    /** Any linked member may view an active network; an archived one only its owner. */
    public Access requireView(UUID groupId, UUID userId) {
        return resolve(groups.findById(groupId).orElseThrow(() -> ApiException.notFound(NOT_FOUND)), userId);
    }

    /**
     * Owner or manager of an active network. Locks the network row first: every change to members or
     * relationships is serialized per network, so the validations cannot be raced.
     */
    public Access requireEdit(UUID groupId, UUID userId) {
        Access access = resolve(lock(groupId), userId);
        requireActive(access);
        if (!access.role().canEdit()) {
            throw ApiException.forbidden("Only the network's owner or managers can change it");
        }
        return access;
    }

    /** The network's owner (archive it, grant manager access). Locks the network row. */
    public Access requireOwner(UUID groupId, UUID userId) {
        Access access = resolve(lock(groupId), userId);
        requireActive(access);
        if (!access.isOwner()) {
            throw ApiException.forbidden("Only the network's owner can do this");
        }
        return access;
    }

    /** The network's owner, whether it is active or archived (to delete it). Locks the network row. */
    public Access requireOwnerAnyState(UUID groupId, UUID userId) {
        Access access = resolve(lock(groupId), userId);
        if (!access.isOwner()) {
            throw ApiException.forbidden("Only the network's owner can do this");
        }
        return access;
    }

    /** Locked, with view access only: for a user acting on their own link (e.g. leaving). */
    public Access requireViewLocked(UUID groupId, UUID userId) {
        return resolve(lock(groupId), userId);
    }

    /** An active member of a network the caller can view. */
    public FamilyMember requireVisibleMember(UUID memberId, UUID userId) {
        FamilyMember member = members.findById(memberId)
                .filter(FamilyMember::isActive)
                .orElseThrow(() -> ApiException.notFound("Family member not found"));
        try {
            requireView(member.getFamilyGroupId(), userId);
        } catch (ApiException e) {
            throw ApiException.notFound("Family member not found");
        }
        return member;
    }

    private FamilyGroup lock(UUID groupId) {
        return groups.lockById(groupId).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    private Access resolve(FamilyGroup group, UUID userId) {
        if (group.isDeleted()) {
            throw ApiException.notFound(NOT_FOUND); // gone for everyone, its owner included
        }
        FamilyMember self = members.findActiveLink(group.getId(), userId)
                .filter(m -> m.getAccessRole().canView())
                .orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        if (!group.isActive() && self.getAccessRole() != AccessRole.OWNER) {
            throw ApiException.notFound(NOT_FOUND);
        }
        return new Access(group, self);
    }

    private static void requireActive(Access access) {
        if (!access.group().isActive()) {
            throw ApiException.conflict("This family network is archived and can no longer be changed");
        }
    }
}
