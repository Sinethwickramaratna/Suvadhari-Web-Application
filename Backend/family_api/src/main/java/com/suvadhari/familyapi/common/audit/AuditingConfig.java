package com.suvadhari.familyapi.common.audit;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Fills created_at / updated_at / created_by / updated_by on every row, as in admin_api:
 * time from the application {@link Clock}; user from the signed-in caller's JWT subject,
 * otherwise none (NULL = written by the system, e.g. the invitation-expiry job).
 *
 * <p>This is row bookkeeping. The security audit trail is {@code FamilyAuditService}.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware", dateTimeProviderRef = "auditingDateTimeProvider")
public class AuditingConfig {

    @Bean
    AuditorAware<UUID> auditorAware() {
        return AuditingConfig::signedInUser;
    }

    @Bean
    DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(clock.instant());
    }

    private static Optional<UUID> signedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            try {
                return Optional.of(UUID.fromString(token.getToken().getSubject()));
            } catch (IllegalArgumentException | NullPointerException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }
}
