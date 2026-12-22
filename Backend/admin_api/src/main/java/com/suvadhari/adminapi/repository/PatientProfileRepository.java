package com.suvadhari.adminapi.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.PatientProfile;
import com.suvadhari.adminapi.model.DirectoryEntry;
import com.suvadhari.adminapi.model.PatientMatch;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PatientProfileRepository extends JpaRepository<PatientProfile, String> {

    Optional<PatientProfile> findByUserId(UUID userId);

    /** How many patient IDs already start with these 9 characters. {@code prefix} is only A-Z and 0-9. */
    @Query("select count(p) from PatientProfile p where p.patientId like concat(:prefix, '%')")
    long countByPrefix(@Param("prefix") String prefix);

    /**
     * Patients whose first, last or full name contains {@code pattern} (already lower case,
     * LIKE wildcards escaped with '\'), or whose patient ID is exactly {@code exactId}.
     */
    @Query("""
            select new com.suvadhari.adminapi.model.PatientMatch(p.patientId, u.firstName, u.lastName, u.legalFullName)
              from PatientProfile p
              join User u on u.id = p.userId
             where p.patientId <> :excludeId
               and (lower(u.firstName) like :pattern escape '\\'
                    or lower(u.lastName) like :pattern escape '\\'
                    or lower(u.legalFullName) like :pattern escape '\\'
                    or p.patientId = :exactId)
             order by u.firstName, u.lastName, p.patientId
            """)
    List<PatientMatch> search(@Param("pattern") String pattern, @Param("exactId") String exactId,
                              @Param("excludeId") String excludeId, Pageable page);

    @Query("""
            select new com.suvadhari.adminapi.model.PatientMatch(p.patientId, u.firstName, u.lastName, u.legalFullName)
              from PatientProfile p
              join User u on u.id = p.userId
             where p.patientId in :ids
            """)
    List<PatientMatch> findMatches(@Param("ids") Collection<String> ids);

    /** Internal directory: the patients among these users. */
    @Query("""
            select new com.suvadhari.adminapi.model.DirectoryEntry(u.id, p.patientId, u.firstName, u.lastName, u.gender, u.status)
              from PatientProfile p
              join User u on u.id = p.userId
             where p.userId in :userIds
            """)
    List<DirectoryEntry> findDirectoryEntries(@Param("userIds") Collection<UUID> userIds);

    /** Internal directory: the patient with this patient ID. */
    @Query("""
            select new com.suvadhari.adminapi.model.DirectoryEntry(u.id, p.patientId, u.firstName, u.lastName, u.gender, u.status)
              from PatientProfile p
              join User u on u.id = p.userId
             where p.patientId = :patientId
            """)
    Optional<DirectoryEntry> findDirectoryEntry(@Param("patientId") String patientId);
}
