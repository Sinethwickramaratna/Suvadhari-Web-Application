package com.suvadhari.familyapi.directory;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Read-only view of the patients admin_api owns. This service never creates, changes or
 * duplicates accounts or patient records; it only refers to them by user id.
 */
public interface UserDirectory {

    /**
     * Profiles of the given users that are patients; unknown ids are simply absent.
     *
     * @throws DirectoryUnavailableException if admin_api cannot be reached
     */
    Map<UUID, DirectoryProfile> findByUserIds(Collection<UUID> userIds);

    /**
     * The patient with this patient ID (e.g. AP1995519001P), if any.
     *
     * @throws DirectoryUnavailableException if admin_api cannot be reached
     */
    Optional<DirectoryProfile> findByPatientId(String patientId);
}
