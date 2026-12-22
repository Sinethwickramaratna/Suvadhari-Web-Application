package com.suvadhari.familyapi.dto.response;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.derivation.Kinship;
import com.suvadhari.familyapi.derivation.Side;

/**
 * Internal (service-to-service) answer for authorized clinical workflows: which registered users
 * are biological relatives of {@code userId}. Identification only. This service holds no clinical
 * data; the caller must apply its own authorization and the relatives' consent before reading any
 * record, and must not treat a family connection as a diagnosis.
 */
public record BiologicalRelativesResponse(UUID userId, List<Relative> relatives) {

    public record Relative(UUID userId, Kinship kinship, String label, Side side, int degree, UUID familyGroupId) {
    }
}
