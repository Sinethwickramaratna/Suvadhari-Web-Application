package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.Hospital;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, UUID> {

    boolean existsByName(String name);

    boolean existsByEmail(String email);
}
