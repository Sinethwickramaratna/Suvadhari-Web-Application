package com.suvadhari.notificationapi.support;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import tools.jackson.databind.json.JsonMapper;

/** The whole service against the embedded PostgreSQL; tokens minted exactly as admin_api mints them. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport extends EmbeddedPostgresSupport {

    @Autowired protected MockMvc mvc;
    @Autowired protected JsonMapper json;
    @Autowired protected JdbcTemplate jdbc;

    @Value("${app.jwt.secret}") private String jwtSecret;
    @Value("${app.internal.api-key}") protected String internalKey;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE notifications");
    }

    protected String token(UUID userId, String role) {
        var key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("suvadhari").issuedAt(now).expiresAt(now.plusSeconds(900))
                .subject(userId.toString()).id(UUID.randomUUID().toString())
                .claim("userId", userId.toString()).claim("username", "user-" + userId.toString().substring(0, 8))
                .claim("role", role).claim("token_type", "access")
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims))
                .getTokenValue();
    }

    /** A notification body as family_api sends it; tests override fields. */
    protected Map<String, Object> notification(UUID recipient, String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("source", "family_api");
        body.put("recipientUserId", recipient);
        body.put("type", "FAMILY_INVITATION_RECEIVED");
        body.put("category", "FAMILY");
        body.put("title", title);
        body.put("body", "Kasun Perera invited you to join “Perera family” as their father.");
        body.put("link", "/family-members");
        return body;
    }

    protected ResultActions send(Map<String, Object> body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/internal/notifications").header("X-Internal-Api-Key", internalKey)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected ResultActions as(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request)
            throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    protected static String read(ResultActions result, String path) throws Exception {
        Object value = JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
        return value == null ? null : value.toString();
    }
}
