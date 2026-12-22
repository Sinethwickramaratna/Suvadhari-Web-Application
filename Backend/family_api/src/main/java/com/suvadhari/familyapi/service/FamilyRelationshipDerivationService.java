package com.suvadhari.familyapi.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.derivation.KinshipCalculator;
import com.suvadhari.familyapi.derivation.KinshipGraph;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.repository.FamilyRelationshipRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Derives extended relationships (grandparents, siblings, aunts and uncles, cousins, nephews and
 * nieces, grandchildren, in-laws...) at read time from the stored PARENT_OF / SPOUSE_OF / SIBLING_OF
 * connections. Nothing derived is ever stored.
 *
 * <p>Loading a network costs two indexed queries (members, connections) and one batched directory
 * call; the derivation itself runs in memory ({@link KinshipCalculator}), so a whole tree is answered
 * without per-relative or recursive queries. Recursive SQL is used where it is the right tool: the
 * unbounded ancestry walk behind the cycle check ({@code FamilyRelationshipRepository#isDescendant}).
 *
 * <p>Hereditary lineage follows BIOLOGICAL parentage only; adoptive, step and guardian connections are
 * returned with their own lineage and are never presented as biological.
 */
@Service
public class FamilyRelationshipDerivationService {

    private final FamilyMemberRepository members;
    private final FamilyRelationshipRepository relationships;
    private final MemberProfileService profiles;
    private final int maxGenerations;

    public FamilyRelationshipDerivationService(FamilyMemberRepository members, FamilyRelationshipRepository relationships,
                                               MemberProfileService profiles, AppProperties properties) {
        this.members = members;
        this.relationships = relationships;
        this.profiles = profiles;
        this.maxGenerations = properties.family().maxDerivationGenerations();
    }

    @Transactional(readOnly = true)
    public FamilyNetworkSnapshot load(UUID familyGroupId) {
        List<FamilyMember> activeMembers = members.findActiveByGroup(familyGroupId);
        List<FamilyRelationship> activeRelationships = relationships.findActiveByGroup(familyGroupId);
        Map<UUID, MemberProfile> resolved = profiles.resolve(activeMembers);
        return new FamilyNetworkSnapshot(familyGroupId, activeMembers, activeRelationships, resolved,
                graphOf(activeMembers, activeRelationships, resolved));
    }

    /** Every relative of {@code memberId}, from that member's perspective, closest first. */
    public List<DerivedRelative> relativesOf(FamilyNetworkSnapshot network, UUID memberId) {
        return new KinshipCalculator(network.graph(), maxGenerations).relativesOf(memberId);
    }

    @Transactional(readOnly = true)
    public List<DerivedRelative> relativesOf(UUID familyGroupId, UUID memberId) {
        return relativesOf(load(familyGroupId), memberId);
    }

    static KinshipGraph graphOf(List<FamilyMember> members, List<FamilyRelationship> relationships,
                                Map<UUID, MemberProfile> profiles) {
        List<KinshipGraph.Person> people = members.stream()
                .map(m -> new KinshipGraph.Person(m.getId(), profiles.get(m.getId()).gender()))
                .toList();
        List<KinshipGraph.Edge> edges = relationships.stream()
                .map(r -> new KinshipGraph.Edge(r.getId(), r.getType(), r.getMemberAId(), r.getMemberBId(),
                        r.getParentageType(), r.getUnionStatus(), r.getEffectiveTo()))
                .toList();
        return KinshipGraph.of(people, edges);
    }
}
