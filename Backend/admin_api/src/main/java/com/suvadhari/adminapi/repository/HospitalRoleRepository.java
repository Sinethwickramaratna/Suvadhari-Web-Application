package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.HospitalRole;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRoleRepository extends JpaRepository<HospitalRole, UUID> {
}
