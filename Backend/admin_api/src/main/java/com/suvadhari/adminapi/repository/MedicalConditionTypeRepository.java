package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.MedicalConditionType;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalConditionTypeRepository extends JpaRepository<MedicalConditionType, UUID> {
}
