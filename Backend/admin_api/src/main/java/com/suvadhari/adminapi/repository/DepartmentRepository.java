package com.suvadhari.backend.repository;

import java.util.UUID;

import com.suvadhari.backend.entity.postgresql.Department;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
}
