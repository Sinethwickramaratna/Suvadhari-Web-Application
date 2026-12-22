package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.HospitalRole;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRoleRepository extends JpaRepository<HospitalRole, UUID> {
}
