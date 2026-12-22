package com.suvadhari.adminapi.repository;

import com.suvadhari.adminapi.entity.postgresql.Province;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProvinceRepository extends JpaRepository<Province, Short> {
}
