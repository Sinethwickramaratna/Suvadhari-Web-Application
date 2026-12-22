package com.suvadhari.adminapi.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.common.util.Hashing;
import com.suvadhari.adminapi.common.util.RandomIds;
import com.suvadhari.adminapi.config.AppProperties;
import com.suvadhari.adminapi.entity.postgresql.VerificationCode;
import com.suvadhari.adminapi.model.VerificationPurpose;
import com.suvadhari.adminapi.repository.VerificationCodeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues and checks e-mail codes. One live code per (e-mail, purpose); a new code
 * replaces the old one. After {@code app.verification.max-attempts} wrong guesses
 * the code is burned and the user must request a new one.
 */
@Service
public class VerificationCodeService {

    private final VerificationCodeRepository repository;
    private final AppProperties properties;
    private final Clock clock;

    public VerificationCodeService(VerificationCodeRepository repository, AppProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    /** Creates a fresh code and returns it in plain text (to be e-mailed, never stored). */
    @Transactional
    public String issue(String email, VerificationPurpose purpose, Duration ttl) {
        repository.deleteByEmailAndPurpose(email, purpose);
        String code = RandomIds.sixDigitCode();
        Instant now = clock.instant();
        repository.save(new VerificationCode(email, purpose, Hashing.sha256Hex(code), now.plus(ttl)));
        return code;
    }

    /**
     * Throws a 400 {@link ApiException} unless {@code code} is the live code for the e-mail.
     * Wrong guesses are counted in their own transaction so they stick even though the caller's
     * transaction rolls back on the exception.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = ApiException.class)
    public void check(String email, VerificationPurpose purpose, String code) {
        VerificationCode record = repository.findByEmailAndPurpose(email, purpose)
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired code. Please request a new one."));

        if (!record.getExpiresAt().isAfter(clock.instant())) {
            repository.delete(record);
            throw ApiException.badRequest("This code has expired. Please request a new one.");
        }
        if (!Hashing.constantTimeEquals(record.getCodeHash(), Hashing.sha256Hex(code == null ? "" : code.trim()))) {
            record.registerFailedAttempt();
            if (record.getAttempts() >= properties.verification().maxAttempts()) {
                repository.delete(record);
                throw ApiException.badRequest("Too many incorrect attempts. Please request a new code.");
            }
            throw ApiException.badRequest("Incorrect code. Please check the code and try again.");
        }
    }

    @Transactional
    public void consume(String email, VerificationPurpose purpose) {
        repository.deleteByEmailAndPurpose(email, purpose);
    }
}
