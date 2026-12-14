package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.AllergyType;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AllergyTypeRepository extends JpaRepository<AllergyType, UUID> {
}
