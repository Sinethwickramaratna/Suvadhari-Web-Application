package com.suvadhari.adminapi.repository;

import com.suvadhari.adminapi.entity.postgresql.PendingRegistration;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, UUID> {

    Optional<PendingRegistration> findByEmail(String email);

    @Modifying(flushAutomatically = true)
    @Query("delete from PendingRegistration p where p.email = :email")
    void deleteByEmail(@Param("email") String email);

    @Modifying
    @Query("delete from PendingRegistration p where p.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
