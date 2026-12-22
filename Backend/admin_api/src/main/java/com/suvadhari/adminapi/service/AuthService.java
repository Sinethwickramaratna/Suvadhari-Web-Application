package com.suvadhari.adminapi.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.common.audit.AuditContext;
import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.common.util.Hashing;
import com.suvadhari.adminapi.common.util.RandomIds;
import com.suvadhari.adminapi.config.AppProperties;
import com.suvadhari.adminapi.entity.postgresql.User;
import com.suvadhari.adminapi.entity.postgresql.UserAuth;
import com.suvadhari.adminapi.model.Account;
import com.suvadhari.adminapi.model.Session;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.UserRepository;
import com.suvadhari.adminapi.user.AccountRules;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Sessions: one login for every role, by user name (user_auth) or e-mail (users).
 *
 * <ul>
 *   <li>Access token: JWT, 15 minutes, carries userId / username / role. The role is read
 *       from the user's active user_roles row.</li>
 *   <li>Refresh token: random 256-bit value in an HttpOnly cookie. Its SHA-256 hash is stored
 *       in user_auth. It lives 30 days with "remember me", 1 hour otherwise. It is replaced
 *       on every refresh (rotation), and each new token gets a full new lifetime.</li>
 * </ul>
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String INVALID_CREDENTIALS = "Invalid username/email or password";
    private static final String SESSION_EXPIRED = AccountService.SESSION_EXPIRED;

    private final UserRepository users;
    private final UserAuthRepository userAuths;
    private final AccountService accounts;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final AppProperties properties;
    private final Clock clock;
    /** Compared against when the user does not exist, so both cases take the same time. */
    private final String timingDummyHash;

    public AuthService(UserRepository users, UserAuthRepository userAuths, AccountService accounts,
                       PasswordEncoder passwordEncoder, TokenService tokens, AppProperties properties, Clock clock) {
        this.users = users;
        this.userAuths = userAuths;
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.properties = properties;
        this.clock = clock;
        this.timingDummyHash = passwordEncoder.encode(RandomIds.urlSafeToken());
    }

    @Transactional
    public Session login(String identifier, String password, boolean rememberMe) {
        Optional<UserAuth> found = findByIdentifier(identifier);
        if (found.isEmpty()) {
            passwordEncoder.matches(password, timingDummyHash);
            log.info("Login failed: unknown account");
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        UserAuth auth = found.get();
        if (!passwordEncoder.matches(password, auth.getPasswordHash())) {
            log.info("Login failed: wrong password for {}", auth.getUsername());
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        User user = users.findById(auth.getUserId()).orElseThrow(() -> ApiException.unauthorized(INVALID_CREDENTIALS));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has been disabled. Please contact support.");
        }
        Account account = accounts.toAccount(user, auth);

        Instant now = clock.instant();
        boolean firstLogin = auth.getLastLoginAt() == null;
        String refreshToken = RandomIds.urlSafeToken();
        Instant refreshExpiresAt = now.plus(refreshTtl(rememberMe));
        auth.startSession(Hashing.sha256Hex(refreshToken), now, refreshExpiresAt, rememberMe);
        auth.recordLogin(now);
        saveAsOwner(auth);

        log.info("Login: {} ({}) rememberMe={}", account.username(), account.role(), rememberMe);
        return new Session(account, tokens.createAccessToken(account), refreshToken, refreshExpiresAt, rememberMe, firstLogin);
    }

    /** Swaps a valid refresh token for a new access token and a new refresh token. */
    @Transactional(noRollbackFor = ApiException.class)
    public Session refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw ApiException.unauthorized(SESSION_EXPIRED);
        }
        String presentedHash = Hashing.sha256Hex(refreshToken);
        UserAuth auth = userAuths.findByRefreshTokenHash(presentedHash)
                .orElseThrow(() -> ApiException.unauthorized(SESSION_EXPIRED));
        User user = users.findById(auth.getUserId()).orElseThrow(() -> ApiException.unauthorized(SESSION_EXPIRED));

        Instant now = clock.instant();
        if (!auth.hasActiveSession(now) || !user.isActive()) {
            auth.endSession();
            saveAsOwner(auth);
            throw ApiException.unauthorized(SESSION_EXPIRED);
        }
        Account account = accounts.toAccount(user, auth);

        boolean rememberMe = auth.isRefreshTokenRememberMe();
        String newToken = RandomIds.urlSafeToken();
        Instant newExpiresAt = now.plus(refreshTtl(rememberMe));
        int updated = userAuths.rotateRefreshToken(auth.getId(), presentedHash, Hashing.sha256Hex(newToken), now, newExpiresAt);
        if (updated != 1) {
            // Another request rotated this token first: this one is stale.
            throw ApiException.unauthorized(SESSION_EXPIRED);
        }
        return new Session(account, tokens.createAccessToken(account), newToken, newExpiresAt, rememberMe, false);
    }

    /** Ends the session that owns this refresh token, if any. Always succeeds. */
    @Transactional
    public void logout(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return;
        }
        userAuths.findByRefreshTokenHash(Hashing.sha256Hex(refreshToken)).ifPresent(auth -> {
            auth.endSession();
            saveAsOwner(auth);
            log.info("Logout: {}", auth.getUsername());
        });
    }

    public Account currentAccount(UUID userId) {
        return accounts.load(userId);
    }

    /** Writes the credential row with updated_by = its own user (the caller is not signed in yet). */
    private void saveAsOwner(UserAuth auth) {
        AuditContext.runAs(auth.getUserId(), () -> userAuths.saveAndFlush(auth));
    }

    private Optional<UserAuth> findByIdentifier(String identifier) {
        if (!StringUtils.hasText(identifier)) {
            return Optional.empty();
        }
        if (AccountRules.looksLikeEmail(identifier)) {
            return users.findByEmail(AccountRules.normalizeEmail(identifier))
                    .flatMap(user -> userAuths.findByUserId(user.getId()));
        }
        return userAuths.findByUsername(AccountRules.normalizeUsername(identifier));
    }

    private Duration refreshTtl(boolean rememberMe) {
        return rememberMe ? properties.refreshToken().rememberMeTtl() : properties.refreshToken().ttl();
    }
}
