package com.suvadhari.backend.repository;

import com.suvadhari.backend.entity.postgresql.Province;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProvinceRepository extends JpaRepository<Province, Short> {
}
