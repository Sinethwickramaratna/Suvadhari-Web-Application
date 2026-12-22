package com.suvadhari.familyapi.dto.response;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.suvadhari.familyapi.derivation.Kinship;
import com.suvadhari.familyapi.derivation.Lineage;
import com.suvadhari.familyapi.derivation.Side;

/**
 * A relative of the selected member, with the relationship as seen from that member.
 *
 * @param isDerived  false = stored connection; true = worked out from the stored ones
 * @param hereditary biological descent line (for hereditary-risk workflows; not a diagnosis)
 * @param via        members between the selected member and this relative
 */
public record RelativeResponse(
        UUID memberId,
        String displayName,
        String label,
        Kinship kinship,
        Lineage lineage,
        Side side,
        int generationsUp,
        int generationsDown,
        Integer degree,
        @JsonProperty("isDerived") boolean derived,
        @JsonProperty("isHereditary") boolean hereditary,
        @JsonProperty("isRegisteredUser") boolean registeredUser,
        List<UUID> via) {
}
