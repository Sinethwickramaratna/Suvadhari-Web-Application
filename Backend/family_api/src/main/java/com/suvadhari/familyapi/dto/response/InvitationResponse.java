package com.suvadhari.familyapi.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.familyapi.model.InvitationStatus;

/**
 * An invitation as its recipient sees it: enough to decide (who invited them, to which network,
 * as whom), and nothing else about the network until they accept.
 *
 * @param memberName       how the family entered the person being linked
 * @param relationToInviter e.g. "Father": what the linked person would be to the inviter
 */
public record InvitationResponse(
        UUID id,
        UUID familyGroupId,
        String familyName,
        UUID familyMemberId,
        String memberName,
        String invitedByName,
        String relationToInviter,
        InvitationStatus status,
        Instant createdAt,
        Instant expiresAt,
        Instant respondedAt) {
}
