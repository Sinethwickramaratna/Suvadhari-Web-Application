package com.suvadhari.adminapi.service;

import java.time.Clock;

import com.suvadhari.adminapi.common.audit.AuditContext;
import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.config.AppProperties;
import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.entity.postgresql.UserAuth;
import com.suvadhari.adminapi.model.VerificationPurpose;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.UserRepository;
import com.suvadhari.adminapi.user.AccountRules;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Forgot password: e-mail a code, confirm the code, set a new password.
 * Resetting the password also signs the account out (its refresh token is cleared).
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final String INVALID_CODE = "Invalid or expired code. Please request a new one.";

    private final UserRepository users;
    private final UserAuthRepository userAuths;
    private final VerificationCodeService codes;
    private final MailService mail;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;

    public PasswordResetService(UserRepository users, UserAuthRepository userAuths, VerificationCodeService codes,
                                MailService mail, PasswordEncoder passwordEncoder, AppProperties properties,
                                Clock clock) {
        this.users = users;
        this.userAuths = userAuths;
        this.codes = codes;
        this.mail = mail;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Sends a reset code if an account uses this e-mail. The caller always gets the same
     * answer, so this endpoint cannot be used to find out which e-mails are registered.
     */
    public void requestReset(String rawEmail) {
        String email = AccountRules.normalizeEmail(rawEmail);
        User user = users.findByEmail(email).orElse(null);
        if (user == null) {
            log.info("Password reset requested for an unknown e-mail");
            return;
        }
        String code = codes.issue(email, VerificationPurpose.PASSWORD_RESET, properties.verification().passwordResetCodeTtl());
        mail.sendPasswordResetCode(email, user.getFirstName(), code);
        log.info("Password reset code sent for user {}", user.getId());
    }

    /** Confirms the code without using it up (the reset step checks it again). */
    public void verifyCode(String rawEmail, String code) {
        codes.check(AccountRules.normalizeEmail(rawEmail), VerificationPurpose.PASSWORD_RESET, code);
    }

    @Transactional
    public void resetPassword(String rawEmail, String code, String newPassword) {
        String email = AccountRules.normalizeEmail(rawEmail);
        codes.check(email, VerificationPurpose.PASSWORD_RESET, code);
        User user = users.findByEmail(email).orElseThrow(() -> ApiException.badRequest(INVALID_CODE));
        UserAuth auth = userAuths.findByUserId(user.getId()).orElseThrow(() -> ApiException.badRequest(INVALID_CODE));
        auth.changePassword(passwordEncoder.encode(newPassword), clock.instant());
        AuditContext.runAs(user.getId(), () -> userAuths.saveAndFlush(auth));
        codes.consume(email, VerificationPurpose.PASSWORD_RESET);
        log.info("Password reset for {}", auth.getUsername());
    }
}
