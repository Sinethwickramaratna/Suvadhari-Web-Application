package com.suvadhari.backend.repository;

import java.util.List;
import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.HospitalStaffProfile;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalStaffProfileRepository extends JpaRepository<HospitalStaffProfile, UUID> {

    List<HospitalStaffProfile> findByUserIdOrderByCreatedAt(UUID userId);

    boolean existsByHospitalIdAndStaffId(UUID hospitalId, String staffId);
}
