package com.suvadhari.adminapi.auth;

import java.time.Clock;
import java.time.Instant;

import com.suvadhari.adminapi.repository.PendingRegistrationRepository;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.VerificationCodeRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Removes expired codes, pending sign-ups and refresh tokens (MongoDB used TTL indexes for this). */
@Component
public class AuthHousekeeping {

    private static final Logger log = LoggerFactory.getLogger(AuthHousekeeping.class);

    private final VerificationCodeRepository codes;
    private final PendingRegistrationRepository pendingRegistrations;
    private final UserAuthRepository userAuths;
    private final Clock clock;

    public AuthHousekeeping(VerificationCodeRepository codes, PendingRegistrationRepository pendingRegistrations,
                            UserAuthRepository userAuths, Clock clock) {
        this.codes = codes;
        this.pendingRegistrations = pendingRegistrations;
        this.userAuths = userAuths;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT15M")
    @Transactional
    public void purgeExpired() {
        Instant now = clock.instant();
        int removedCodes = codes.deleteExpired(now);
        int removedPending = pendingRegistrations.deleteExpired(now);
        int clearedSessions = userAuths.clearExpiredRefreshTokens(now);
        if (removedCodes + removedPending + clearedSessions > 0) {
            log.info("Housekeeping: removed {} codes, {} pending registrations, cleared {} expired sessions",
                    removedCodes, removedPending, clearedSessions);
        }
    }
}
