package com.suvadhari.familyapi.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.dto.response.FamilyTreeResponse;
import com.suvadhari.familyapi.dto.response.RelationshipResponse;
import com.suvadhari.familyapi.dto.response.RelativeResponse;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.mapper.FamilyMapper;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyAccessService.Access;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The family-tree graph for the client, and a member's list of relatives. */
@Service
public class FamilyTreeService {

    private final FamilyAccessService access;
    private final FamilyRelationshipDerivationService derivation;
    private final FamilyInvitationService invitations;

    public FamilyTreeService(FamilyAccessService access, FamilyRelationshipDerivationService derivation,
                             FamilyInvitationService invitations) {
        this.access = access;
        this.derivation = derivation;
        this.invitations = invitations;
    }

    /** The network centred on {@code rootMemberId} (default: the caller's own member record). */
    @Transactional(readOnly = true)
    public FamilyTreeResponse tree(UUID groupId, UUID rootMemberId, CurrentUser caller) {
        Access grant = access.requireView(groupId, caller.userId());
        UUID rootId = rootMemberId != null ? rootMemberId : grant.self().getId();
        FamilyNetworkSnapshot network = derivation.load(groupId);
        if (network.member(rootId) == null) {
            throw ApiException.notFound("Family member not found");
        }

        Map<UUID, DerivedRelative> relatives = derivation.relativesOf(network, rootId).stream()
                .collect(Collectors.toMap(DerivedRelative::memberId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Map<UUID, Integer> generations = network.graph().generationsFrom(rootId);
        Set<UUID> pending = grant.canEdit() ? invitations.pendingByMember(groupId).keySet() : Set.of();

        List<FamilyTreeResponse.Node> nodes = new ArrayList<>();
        for (FamilyMember m : network.members()) {
            MemberProfile profile = network.profiles().get(m.getId());
            DerivedRelative relation = relatives.get(m.getId());
            nodes.add(new FamilyTreeResponse.Node(
                    m.getId(), profile.displayName(), profile.firstName(), profile.lastName(), profile.gender(),
                    m.isRegisteredUser() ? null : profile.birthYear(),
                    m.isRegisteredUser(), m.getId().equals(rootId), m.isLinkedTo(caller.userId()),
                    pending.contains(m.getId()),
                    generations.get(m.getId()),
                    relation == null ? null : relation.label(),
                    relation == null ? null : relation.kinship(),
                    relation == null ? null : relation.lineage(),
                    relation == null ? null : relation.side(),
                    relation == null ? null : relation.derived(),
                    relation == null ? null : relation.hereditary()));
        }

        List<FamilyTreeResponse.Edge> edges = new ArrayList<>();
        for (FamilyRelationship r : network.relationships()) {
            RelationshipResponse stored = FamilyMapper.relationship(r, network.profiles());
            edges.add(new FamilyTreeResponse.Edge(r.getId(), r.getMemberAId(), r.getMemberBId(),
                    FamilyTreeResponse.Edge.typeOf(r.getType()), r.getParentageType(), r.getUnionStatus(),
                    stored.label(), null, null, false));
        }
        for (DerivedRelative relation : relatives.values()) {
            if (relation.derived()) {
                edges.add(new FamilyTreeResponse.Edge(null, rootId, relation.memberId(), "DERIVED", null, null,
                        relation.label(), relation.kinship(), relation.lineage(), true));
            }
        }
        return new FamilyTreeResponse(groupId, grant.group().getFamilyName(), rootId, grant.role(), nodes, edges);
    }

    /** Every relative of the member with its label; {@code hereditaryOnly} keeps biological descent lines. */
    @Transactional(readOnly = true)
    public List<RelativeResponse> relatives(UUID memberId, CurrentUser caller, boolean hereditaryOnly) {
        FamilyMember member = access.requireVisibleMember(memberId, caller.userId());
        FamilyNetworkSnapshot network = derivation.load(member.getFamilyGroupId());
        return derivation.relativesOf(network, memberId).stream()
                .filter(r -> !hereditaryOnly || r.hereditary())
                .map(r -> FamilyMapper.relative(r, network.profiles().get(r.memberId()), network.member(r.memberId())))
                .toList();
    }
}
