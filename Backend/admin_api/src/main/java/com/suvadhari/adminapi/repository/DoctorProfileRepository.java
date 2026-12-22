package com.suvadhari.backend.repository;

import java.util.Optional;
import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.DoctorProfile;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, UUID> {

    Optional<DoctorProfile> findByUserId(UUID userId);

    boolean existsByMedicalLicenseId(String medicalLicenseId);
}
