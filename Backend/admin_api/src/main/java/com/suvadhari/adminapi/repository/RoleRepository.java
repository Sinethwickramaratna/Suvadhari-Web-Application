package com.suvadhari.adminapi.repository;

import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.RoleEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<RoleEntity, UUID> {

    Optional<RoleEntity> findByName(String name);
}
