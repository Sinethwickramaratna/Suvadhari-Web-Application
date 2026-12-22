package com.suvadhari.adminapi.repository;

import com.suvadhari.adminapi.entity.postgresql.VerificationCode;
import com.suvadhari.adminapi.model.VerificationPurpose;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, UUID> {

    Optional<VerificationCode> findByEmailAndPurpose(String email, VerificationPurpose purpose);

    @Modifying(flushAutomatically = true)
    @Query("delete from VerificationCode v where v.email = :email and v.purpose = :purpose")
    void deleteByEmailAndPurpose(@Param("email") String email, @Param("purpose") VerificationPurpose purpose);

    @Modifying
    @Query("delete from VerificationCode v where v.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
