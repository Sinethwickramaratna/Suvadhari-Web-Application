package com.suvadhari.familyapi.dto.response;

import java.util.List;

/** The new member, the connections created with it, and the invitation if one was sent. */
public record AddFamilyMemberResponse(
        FamilyMemberResponse member,
        List<RelationshipResponse> relationships,
        PendingInvitationSummary invitation) {
}
