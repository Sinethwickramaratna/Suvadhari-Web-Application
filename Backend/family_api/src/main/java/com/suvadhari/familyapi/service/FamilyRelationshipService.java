package com.suvadhari.familyapi.service;

import static com.suvadhari.familyapi.service.FamilyAuditService.details;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.common.error.ApiException;
import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.dto.request.CreateRelationshipRequest;
import com.suvadhari.familyapi.dto.response.MemberRelationshipsResponse;
import com.suvadhari.familyapi.dto.response.RelationshipResponse;
import com.suvadhari.familyapi.dto.response.RelativeResponse;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.entity.FamilyRelationship;
import com.suvadhari.familyapi.mapper.FamilyMapper;
import com.suvadhari.familyapi.model.FamilyRelation;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;
import com.suvadhari.familyapi.repository.FamilyRelationshipRepository;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyAccessService.Access;
import com.suvadhari.familyapi.service.FamilyAuditService.Action;
import com.suvadhari.familyapi.service.FamilyAuditService.Target;
import com.suvadhari.familyapi.validation.RelationshipRules;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stored connections: create (validated), list, remove (soft), and a member's view of them. */
@Service
public class FamilyRelationshipService {

    private final FamilyAccessService access;
    private final FamilyMemberRepository members;
    private final FamilyRelationshipRepository relationships;
    private final RelationshipRules rules;
    private final FamilyAuditService audit;
    private final MemberProfileService profiles;
    private final FamilyRelationshipDerivationService derivation;
    private final Clock clock;

    public FamilyRelationshipService(FamilyAccessService access, FamilyMemberRepository members,
                                     FamilyRelationshipRepository relationships, RelationshipRules rules,
                                     FamilyAuditService audit, MemberProfileService profiles,
                                     FamilyRelationshipDerivationService derivation, Clock clock) {
        this.access = access;
        this.members = members;
        this.relationships = relationships;
        this.rules = rules;
        this.audit = audit;
        this.profiles = profiles;
        this.derivation = derivation;
        this.clock = clock;
    }

    @Transactional
    public RelationshipResponse create(UUID groupId, CurrentUser caller, CreateRelationshipRequest request) {
        Access grant = access.requireEdit(groupId, caller.userId());
        FamilyMember a = requireMemberIn(groupId, request.memberAId());
        FamilyMember b = requireMemberIn(groupId, request.memberBId());

        RelationshipType type = request.relationshipType();
        FamilyMember first = a;
        FamilyMember second = b;
        if (request.relation() != null) {
            FamilyRelation relation = request.relation();
            requireGenderFits(relation, profiles.resolve(a).gender(), a.getFirstName());
            type = relation.type();
            if (type == RelationshipType.PARENT_OF && !relation.relativeIsMemberA()) {
                first = b; // "A is the SON of B": B is the parent
                second = a;
            }
        }
        FamilyRelationship created = createWithin(grant, caller.userId(), first, second, type,
                request.parentageType(), request.unionStatus(), request.effectiveFrom(), request.effectiveTo());
        return FamilyMapper.relationship(created, profiles.resolve(first).gender());
    }

    /**
     * The one path that stores a connection. The caller must already hold edit access (and with it the
     * network lock) from {@link FamilyAccessService#requireEdit}.
     */
    FamilyRelationship createWithin(Access grant, UUID actorUserId, FamilyMember a, FamilyMember b,
                                    RelationshipType type, ParentageType parentage, UnionStatus unionStatus,
                                    LocalDate effectiveFrom, LocalDate effectiveTo) {
        rules.check(new RelationshipRules.Proposal(grant.groupId(), a, b, type, parentage, unionStatus,
                effectiveFrom, effectiveTo));
        // Flushed straight away: the next check in the same transaction (e.g. a second parent link,
        // or the recursive ancestry query) must see this row.
        FamilyRelationship saved = relationships.saveAndFlush(new FamilyRelationship(UUID.randomUUID(), grant.groupId(),
                a.getId(), b.getId(), type, parentage, unionStatus, effectiveFrom, effectiveTo));
        audit.record(grant.groupId(), actorUserId, Action.RELATIONSHIP_ADDED, Target.RELATIONSHIP, saved.getId(),
                details("memberAId", saved.getMemberAId(), "memberBId", saved.getMemberBId(),
                        "type", saved.getType(), "parentageType", saved.getParentageType(),
                        "unionStatus", saved.getUnionStatus()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<RelationshipResponse> list(UUID groupId, CurrentUser caller) {
        access.requireView(groupId, caller.userId());
        FamilyNetworkSnapshot network = derivation.load(groupId);
        return network.relationships().stream()
                .map(r -> FamilyMapper.relationship(r, network.profiles()))
                .toList();
    }

    /** Marks the connection REMOVED. The members (and any accounts behind them) are untouched. */
    @Transactional
    public void remove(UUID relationshipId, CurrentUser caller) {
        FamilyRelationship relationship = relationships.findById(relationshipId)
                .filter(FamilyRelationship::isActive)
                .orElseThrow(() -> ApiException.notFound("Relationship not found"));
        Access grant;
        try {
            grant = access.requireEdit(relationship.getFamilyGroupId(), caller.userId());
        } catch (ApiException e) {
            throw e.getStatus() == HttpStatus.NOT_FOUND ? ApiException.notFound("Relationship not found") : e;
        }
        removeWithin(grant, caller.userId(), relationship, "REMOVED_BY_USER");
    }

    void removeWithin(Access grant, UUID actorUserId, FamilyRelationship relationship, String reason) {
        relationship.remove(clock.instant());
        relationships.save(relationship);
        audit.record(grant.groupId(), actorUserId, Action.RELATIONSHIP_REMOVED, Target.RELATIONSHIP,
                relationship.getId(), details("memberAId", relationship.getMemberAId(),
                        "memberBId", relationship.getMemberBId(), "type", relationship.getType(), "reason", reason));
    }

    /** The member's stored connections and every relationship derived from them, from the member's side. */
    @Transactional(readOnly = true)
    public MemberRelationshipsResponse forMember(UUID memberId, CurrentUser caller) {
        FamilyMember member = access.requireVisibleMember(memberId, caller.userId());
        FamilyNetworkSnapshot network = derivation.load(member.getFamilyGroupId());
        List<DerivedRelative> relatives = derivation.relativesOf(network, memberId);
        List<RelativeResponse> direct = relatives.stream().filter(r -> !r.derived())
                .map(r -> FamilyMapper.relative(r, network.profiles().get(r.memberId()), network.member(r.memberId())))
                .toList();
        List<RelativeResponse> derived = relatives.stream().filter(DerivedRelative::derived)
                .map(r -> FamilyMapper.relative(r, network.profiles().get(r.memberId()), network.member(r.memberId())))
                .toList();
        List<RelationshipResponse> stored = network.relationships().stream()
                .filter(r -> r.involves(memberId))
                .map(r -> FamilyMapper.relationship(r, network.profiles()))
                .toList();
        return new MemberRelationshipsResponse(memberId, direct, derived, stored);
    }

    FamilyMember requireMemberIn(UUID groupId, UUID memberId) {
        return members.findById(memberId)
                .filter(FamilyMember::isActive)
                .filter(m -> m.getFamilyGroupId().equals(groupId))
                .orElseThrow(() -> ApiException.badRequest("Both people must be current members of this family network"));
    }

    /** "Father" needs a male relative, "Mother" a female one; neutral words fit anyone. */
    static void requireGenderFits(FamilyRelation relation, Gender gender, String name) {
        Gender implied = relation.impliedGender();
        if (implied != null && gender != null && implied != gender) {
            throw ApiException.badRequest(name + " is recorded as " + gender.name().toLowerCase()
                    + ", which does not match \"" + relation.name().toLowerCase()
                    + "\". Use parent, child, sibling or spouse instead.");
        }
    }
}
