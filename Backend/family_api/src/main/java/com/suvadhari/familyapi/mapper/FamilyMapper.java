package com.suvadhari.familyapi.mapper;

import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.derivation.RelationshipLabels;
import com.suvadhari.familyapi.dto.response.FamilyGroupResponse;
import com.suvadhari.familyapi.dto.response.FamilyMemberResponse;
import com.suvadhari.familyapi.dto.response.PendingInvitationSummary;
import com.suvadhari.familyapi.dto.response.RelationshipResponse;
import com.suvadhari.familyapi.dto.response.RelativeResponse;
import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.entity.FamilyInvitation;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.service.MemberProfile;

/**
 * Entity to API mapping, including what each caller may see. One place decides visibility: the
 * full birth date of an unlinked relative only goes to the network's editors; nothing about a
 * linked account beyond its name and gender is ever returned.
 */
public final class FamilyMapper {

    private FamilyMapper() {
    }

    public static FamilyGroupResponse group(FamilyGroup group, UUID myMemberId, AccessRole myRole, long memberCount) {
        return new FamilyGroupResponse(group.getId(), group.getFamilyName(), group.getDescription(), group.getStatus(),
                myMemberId, myRole, memberCount, group.getCreatedAt(), group.getUpdatedAt(), group.getArchivedAt());
    }

    /**
     * @param viewerUserId      who is asking
     * @param viewerCanEdit     whether they are an owner / manager of the network
     * @param pendingInvitation the member's open invitation, if any
     */
    public static FamilyMemberResponse member(FamilyMember member, MemberProfile profile, UUID viewerUserId,
                                              boolean viewerCanEdit, FamilyInvitation pendingInvitation) {
        boolean linked = member.isRegisteredUser();
        return new FamilyMemberResponse(
                member.getId(),
                member.getFamilyGroupId(),
                profile.displayName(),
                profile.firstName(),
                profile.lastName(),
                profile.gender(),
                linked ? null : profile.birthYear(),
                linked || !viewerCanEdit ? null : profile.dateOfBirth(),
                linked,
                member.isLinkedTo(viewerUserId),
                linked ? member.getAccessRole() : null,
                viewerCanEdit && pendingInvitation != null ? invitationSummary(pendingInvitation) : null,
                member.getCreatedAt());
    }

    public static PendingInvitationSummary invitationSummary(FamilyInvitation invitation) {
        return new PendingInvitationSummary(invitation.getId(), invitation.getCreatedAt(), invitation.getExpiresAt());
    }

    /** @param memberAGender gender of member A, for the role label ("Father" / "Mother" / "Parent") */
    public static RelationshipResponse relationship(FamilyRelationship r, Gender memberAGender) {
        return new RelationshipResponse(r.getId(), r.getFamilyGroupId(), r.getMemberAId(), r.getMemberBId(), r.getType(),
                r.getParentageType(), r.getUnionStatus(), r.getEffectiveFrom(), r.getEffectiveTo(),
                RelationshipLabels.storedEdge(r.getType(), r.getParentageType(), r.getUnionStatus(), r.getEffectiveTo(),
                        memberAGender),
                r.getCreatedAt());
    }

    public static RelationshipResponse relationship(FamilyRelationship r, Map<UUID, MemberProfile> profiles) {
        MemberProfile a = profiles.get(r.getMemberAId());
        return relationship(r, a == null ? null : a.gender());
    }

    public static RelativeResponse relative(DerivedRelative r, MemberProfile profile, FamilyMember member) {
        return new RelativeResponse(r.memberId(), profile == null ? null : profile.displayName(), r.label(), r.kinship(),
                r.lineage(), r.side(), r.generationsUp(), r.generationsDown(), r.degree(), r.derived(), r.hereditary(),
                member != null && member.isRegisteredUser(), r.via());
    }
}
