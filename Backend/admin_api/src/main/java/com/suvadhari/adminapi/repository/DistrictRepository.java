package com.suvadhari.backend.repository;

import com.suvadhari.backend.entity.postgresql.District;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DistrictRepository extends JpaRepository<District, Short> {
}
