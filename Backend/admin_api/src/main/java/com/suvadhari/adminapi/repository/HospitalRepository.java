package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.Hospital;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, UUID> {

    boolean existsByName(String name);

    boolean existsByEmail(String email);
}
