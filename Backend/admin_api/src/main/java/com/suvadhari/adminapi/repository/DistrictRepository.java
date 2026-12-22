package com.suvadhari.adminapi.repository;

import com.suvadhari.adminapi.entity.postgresql.District;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DistrictRepository extends JpaRepository<District, Short> {
}
