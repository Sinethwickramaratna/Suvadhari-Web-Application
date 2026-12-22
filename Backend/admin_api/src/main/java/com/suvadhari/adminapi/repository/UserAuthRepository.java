package com.suvadhari.adminapi.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.UserAuth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAuthRepository extends JpaRepository<UserAuth, UUID> {

    Optional<UserAuth> findByUsername(String username);

    Optional<UserAuth> findByUserId(UUID userId);

    Optional<UserAuth> findByRefreshTokenHash(String refreshTokenHash);

    boolean existsByUsername(String username);

    /**
     * Swaps the refresh token only if the presented one is still current and unexpired.
     * Compare-and-set: of two concurrent refreshes with the same token exactly one wins
     * (returns 1); the other gets 0 and must be rejected.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update UserAuth a
               set a.refreshTokenHash = :newHash,
                   a.refreshTokenIssuedAt = :issuedAt,
                   a.refreshTokenExpiresAt = :expiresAt,
                   a.updatedAt = :issuedAt,
                   a.updatedBy = a.userId,
                   a.version = a.version + 1
             where a.id = :id
               and a.refreshTokenHash = :oldHash
               and a.refreshTokenExpiresAt > :issuedAt
            """)
    int rotateRefreshToken(@Param("id") UUID id,
                           @Param("oldHash") String oldHash,
                           @Param("newHash") String newHash,
                           @Param("issuedAt") Instant issuedAt,
                           @Param("expiresAt") Instant expiresAt);

    /** Housekeeping: forget refresh tokens that can no longer be used. */
    @Modifying
    @Query("""
            update UserAuth a
               set a.refreshTokenHash = null,
                   a.refreshTokenIssuedAt = null,
                   a.refreshTokenExpiresAt = null,
                   a.refreshTokenRememberMe = false,
                   a.updatedAt = :now,
                   a.updatedBy = null,
                   a.version = a.version + 1
             where a.refreshTokenExpiresAt < :now
            """)
    int clearExpiredRefreshTokens(@Param("now") Instant now);
}
