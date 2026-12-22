package com.suvadhari.familyapi.dto.response;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.suvadhari.familyapi.derivation.Kinship;
import com.suvadhari.familyapi.derivation.Lineage;
import com.suvadhari.familyapi.derivation.Side;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

/**
 * Graph for the interactive family tree, centred on one member. Nodes = members, edges = stored
 * connections ({@code isDerived=false}) plus one root-to-relative edge per derived relationship
 * ({@code isDerived=true}). All derivation is done here; the client only draws.
 */
public record FamilyTreeResponse(
        UUID familyGroupId,
        String familyName,
        UUID rootMemberId,
        AccessRole myAccessRole,
        List<Node> members,
        List<Edge> relationships) {

    /**
     * @param generation      layout row relative to the root (negative = older); null if not connected
     * @param relationToRoot  e.g. "Paternal grandmother"; null for the root and unconnected members
     */
    public record Node(
            UUID id,
            String name,
            String firstName,
            String lastName,
            Gender gender,
            Integer birthYear,
            @JsonProperty("isRegisteredUser") boolean registeredUser,
            @JsonProperty("isRoot") boolean root,
            @JsonProperty("isCurrentUser") boolean currentUser,
            @JsonProperty("hasPendingInvitation") boolean pendingInvitation,
            Integer generation,
            String relationToRoot,
            Kinship kinship,
            Lineage lineage,
            Side side,
            @JsonProperty("isDerived") Boolean derived,
            @JsonProperty("isHereditary") Boolean hereditary) {
    }

    /**
     * @param id     the stored relationship id; null for derived edges
     * @param type   PARENT_OF / SPOUSE_OF / SIBLING_OF, or DERIVED
     * @param source for PARENT_OF the parent; for derived edges the root
     */
    public record Edge(
            UUID id,
            UUID source,
            UUID target,
            String type,
            ParentageType parentageType,
            UnionStatus unionStatus,
            String label,
            Kinship kinship,
            Lineage lineage,
            @JsonProperty("isDerived") boolean derived) {

        public static String typeOf(RelationshipType type) {
            return type.name();
        }
    }
}
