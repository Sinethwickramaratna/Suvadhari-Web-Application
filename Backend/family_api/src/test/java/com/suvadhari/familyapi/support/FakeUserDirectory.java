package com.suvadhari.familyapi.support;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.suvadhari.familyapi.directory.DirectoryProfile;
import com.suvadhari.familyapi.directory.DirectoryUnavailableException;
import com.suvadhari.familyapi.directory.UserDirectory;
import com.suvadhari.familyapi.model.Gender;

/** In-memory stand-in for admin_api's patient directory. Read-only, like the real one. */
public class FakeUserDirectory implements UserDirectory {

    private final Map<UUID, DirectoryProfile> byUserId = new ConcurrentHashMap<>();
    private volatile boolean down;

    public DirectoryProfile register(String patientId, String firstName, String lastName, Gender gender) {
        DirectoryProfile profile = new DirectoryProfile(UUID.randomUUID(), patientId, firstName, lastName, gender, true);
        byUserId.put(profile.userId(), profile);
        return profile;
    }

    public void reset() {
        byUserId.clear();
        down = false;
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    @Override
    public Map<UUID, DirectoryProfile> findByUserIds(Collection<UUID> userIds) {
        failIfDown();
        return userIds.stream().map(byUserId::get).filter(Objects::nonNull)
                .collect(Collectors.toMap(DirectoryProfile::userId, Function.identity(), (a, b) -> a));
    }

    @Override
    public Optional<DirectoryProfile> findByPatientId(String patientId) {
        failIfDown();
        return byUserId.values().stream().filter(p -> p.patientId().equals(patientId)).findFirst();
    }

    private void failIfDown() {
        if (down) {
            throw new DirectoryUnavailableException("directory down (test)", null);
        }
    }
}
