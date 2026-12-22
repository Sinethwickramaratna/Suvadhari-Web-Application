package com.suvadhari.adminapi.repository;

import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.Department;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
}
