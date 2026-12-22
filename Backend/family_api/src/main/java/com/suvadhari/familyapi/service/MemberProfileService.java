package com.suvadhari.familyapi.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.suvadhari.familyapi.directory.DirectoryProfile;
import com.suvadhari.familyapi.directory.DirectoryUnavailableException;
import com.suvadhari.familyapi.directory.UserDirectory;
import com.suvadhari.familyapi.entity.FamilyMember;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Resolves members to display profiles with one batched directory call per request. If admin_api is
 * unreachable the tree still renders, from the names the family entered.
 */
@Service
public class MemberProfileService {

    private static final Logger log = LoggerFactory.getLogger(MemberProfileService.class);

    private final UserDirectory directory;

    public MemberProfileService(UserDirectory directory) {
        this.directory = directory;
    }

    public Map<UUID, MemberProfile> resolve(Collection<FamilyMember> members) {
        Map<UUID, DirectoryProfile> accounts = lookupAccounts(members);
        Map<UUID, MemberProfile> profiles = new LinkedHashMap<>();
        for (FamilyMember m : members) {
            DirectoryProfile account = m.getUserId() == null ? null : accounts.get(m.getUserId());
            profiles.put(m.getId(), account != null
                    ? new MemberProfile(m.getId(), account.firstName(), account.lastName(), account.gender(), null, true)
                    : new MemberProfile(m.getId(), m.getFirstName(), m.getLastName(), m.getGender(),
                            m.isRegisteredUser() ? null : m.getDateOfBirth(), false));
        }
        return profiles;
    }

    public MemberProfile resolve(FamilyMember member) {
        return resolve(java.util.List.of(member)).get(member.getId());
    }

    private Map<UUID, DirectoryProfile> lookupAccounts(Collection<FamilyMember> members) {
        var userIds = members.stream().map(FamilyMember::getUserId).filter(Objects::nonNull).distinct().toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        try {
            return directory.findByUserIds(userIds);
        } catch (DirectoryUnavailableException e) {
            log.warn("Directory unavailable, showing family-entered names: {}", e.getMessage());
            return Map.of();
        }
    }
}
