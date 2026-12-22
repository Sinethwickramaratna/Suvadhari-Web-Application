package com.suvadhari.adminapi.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.suvadhari.adminapi.config.AppProperties;
import com.suvadhari.adminapi.model.AccessToken;
import com.suvadhari.adminapi.model.Account;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Issues the short-lived access token (JWT, 15 minutes by default).
 *
 * <p>Claims: {@code sub} and {@code userId} = user id, {@code username}, {@code role},
 * plus the standard {@code iss}, {@code iat}, {@code exp} and {@code jti}.
 */
@Service
public class TokenService {

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_USERNAME = "username";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_TOKEN_TYPE = "token_type";
    public static final String ACCESS_TOKEN_TYPE = "access";

    private final JwtEncoder encoder;
    private final AppProperties properties;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, AppProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public AccessToken createAccessToken(Account account) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.jwt().accessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.jwt().issuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(account.userId().toString())
                .id(UUID.randomUUID().toString())
                .claim(CLAIM_USER_ID, account.userId().toString())
                .claim(CLAIM_USERNAME, account.username())
                .claim(CLAIM_ROLE, account.role().name())
                .claim(CLAIM_TOKEN_TYPE, ACCESS_TOKEN_TYPE)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(value, expiresAt, properties.jwt().accessTokenTtl().toSeconds());
    }
}
