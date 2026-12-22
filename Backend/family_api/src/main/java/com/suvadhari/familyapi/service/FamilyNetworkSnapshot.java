package com.suvadhari.familyapi.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.derivation.KinshipGraph;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;

/**
 * One network read once per request: its active members, its active connections, the members'
 * display profiles and the in-memory graph derivation runs on.
 */
public record FamilyNetworkSnapshot(
        UUID familyGroupId,
        List<FamilyMember> members,
        List<FamilyRelationship> relationships,
        Map<UUID, MemberProfile> profiles,
        KinshipGraph graph) {

    public FamilyMember member(UUID memberId) {
        return members.stream().filter(m -> m.getId().equals(memberId)).findFirst().orElse(null);
    }
}
