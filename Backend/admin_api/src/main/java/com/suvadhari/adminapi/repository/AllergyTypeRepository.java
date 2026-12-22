package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.AllergyType;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AllergyTypeRepository extends JpaRepository<AllergyType, UUID> {
}
