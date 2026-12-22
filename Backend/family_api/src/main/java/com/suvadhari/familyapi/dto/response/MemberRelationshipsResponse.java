package com.suvadhari.familyapi.dto.response;

import java.util.List;
import java.util.UUID;

/** A member's stored connections and the relationships derived from them, from that member's side. */
public record MemberRelationshipsResponse(
        UUID memberId,
        List<RelativeResponse> direct,
        List<RelativeResponse> derived,
        List<RelationshipResponse> storedRelationships) {
}
