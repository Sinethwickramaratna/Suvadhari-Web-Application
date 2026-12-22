package com.suvadhari.familyapi.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.derivation.DerivedRelative;
import com.suvadhari.familyapi.dto.response.BiologicalRelativesResponse;
import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.entity.FamilyMember;
import com.suvadhari.familyapi.model.MemberStatus;
import com.suvadhari.familyapi.repository.FamilyGroupRepository;
import com.suvadhari.familyapi.repository.FamilyMemberRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Support for authorized clinical workflows (hereditary risk): identifies which <em>registered</em>
 * users are biological relatives of a patient, across every network the patient is linked into.
 *
 * <p>Identification only. There is no family medical-history table and no clinical data here; the
 * calling clinical service reads its own records and must apply its own authorization and the
 * relatives' consent first. Unregistered relatives are left out: they have no records to read, and
 * nothing is assumed about their health. Adoptive, step, guardian and marriage ties are never included.
 */
@Service
public class HereditaryRelativesService {

    private final FamilyMemberRepository members;
    private final FamilyGroupRepository groups;
    private final FamilyRelationshipDerivationService derivation;

    public HereditaryRelativesService(FamilyMemberRepository members, FamilyGroupRepository groups,
                                      FamilyRelationshipDerivationService derivation) {
        this.members = members;
        this.groups = groups;
        this.derivation = derivation;
    }

    @Transactional(readOnly = true)
    public BiologicalRelativesResponse biologicalRelatives(UUID userId, int maxDegree) {
        Map<UUID, BiologicalRelativesResponse.Relative> closest = new HashMap<>();
        for (FamilyMember link : members.findByUserIdAndStatus(userId, MemberStatus.ACTIVE)) {
            if (!groups.findById(link.getFamilyGroupId()).map(FamilyGroup::isActive).orElse(false)) {
                continue;
            }
            FamilyNetworkSnapshot network = derivation.load(link.getFamilyGroupId());
            for (DerivedRelative relative : derivation.relativesOf(network, link.getId())) {
                if (!relative.hereditary() || relative.degree() == null || relative.degree() > maxDegree) {
                    continue;
                }
                FamilyMember member = network.member(relative.memberId());
                if (member == null || member.getUserId() == null || member.getUserId().equals(userId)) {
                    continue;
                }
                var candidate = new BiologicalRelativesResponse.Relative(member.getUserId(), relative.kinship(),
                        relative.label(), relative.side(), relative.degree(), link.getFamilyGroupId());
                closest.merge(member.getUserId(), candidate, (a, b) -> b.degree() < a.degree() ? b : a);
            }
        }
        List<BiologicalRelativesResponse.Relative> sorted = closest.values().stream()
                .sorted(Comparator.comparingInt(BiologicalRelativesResponse.Relative::degree))
                .toList();
        return new BiologicalRelativesResponse(userId, sorted);
    }
}
