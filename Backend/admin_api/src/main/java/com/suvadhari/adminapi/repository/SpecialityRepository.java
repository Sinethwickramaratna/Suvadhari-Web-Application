package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.Speciality;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialityRepository extends JpaRepository<Speciality, UUID> {
}
