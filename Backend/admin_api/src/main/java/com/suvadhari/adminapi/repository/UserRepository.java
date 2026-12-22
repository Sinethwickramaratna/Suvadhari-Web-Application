package com.suvadhari.adminapi.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.model.AccountRow;
import com.suvadhari.adminapi.model.RoleAssignmentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Every account with its user name and active role (admin listing). */
    @Query("""
            select new com.suvadhari.adminapi.model.AccountRow(
                       u.id, a.username, u.email, u.firstName, u.lastName, u.status, r.name, u.createdAt)
              from User u
              join UserAuth a on a.userId = u.id
              left join UserRole ur on ur.userId = u.id and ur.status = :active
              left join RoleEntity r on r.id = ur.roleId
             order by u.createdAt, u.id
            """)
    List<AccountRow> findAllAccounts(@Param("active") RoleAssignmentStatus active);
}
