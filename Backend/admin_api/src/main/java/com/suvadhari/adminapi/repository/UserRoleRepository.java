package com.suvadhari.adminapi.repository;

import java.util.List;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.UserRole;
import com.suvadhari.adminapi.model.RoleAssignmentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    /** Names of the user's roles with the given status, oldest assignment first. */
    @Query("""
            select r.name
              from UserRole ur
              join RoleEntity r on r.id = ur.roleId
             where ur.userId = :userId and ur.status = :status
             order by ur.assignedAt, ur.id
            """)
    List<String> findRoleNames(@Param("userId") UUID userId, @Param("status") RoleAssignmentStatus status);
}
