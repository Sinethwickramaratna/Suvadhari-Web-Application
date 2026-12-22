package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.MedicalConditionType;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalConditionTypeRepository extends JpaRepository<MedicalConditionType, UUID> {
}
