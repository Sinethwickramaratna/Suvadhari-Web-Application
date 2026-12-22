package com.suvadhari.familyapi.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Shown to the network's editors on a member waiting for its invitation to be answered. */
public record PendingInvitationSummary(UUID id, Instant createdAt, Instant expiresAt) {
}
