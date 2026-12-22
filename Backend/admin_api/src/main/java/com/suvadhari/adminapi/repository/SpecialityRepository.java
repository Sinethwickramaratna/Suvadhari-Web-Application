package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.Speciality;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialityRepository extends JpaRepository<Speciality, UUID> {
}
