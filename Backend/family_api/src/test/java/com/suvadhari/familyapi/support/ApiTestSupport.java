package com.suvadhari.familyapi.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.suvadhari.familyapi.directory.DirectoryProfile;
import com.suvadhari.familyapi.directory.UserDirectory;
import com.suvadhari.familyapi.model.Gender;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tools.jackson.databind.json.JsonMapper;

/**
 * The whole service against the embedded PostgreSQL (real Flyway schema). Access tokens are minted
 * here exactly as admin_api mints them (same secret, issuer and claims); admin_api's directory is
 * an in-memory fake.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport extends EmbeddedPostgresSupport {

    @TestConfiguration
    static class FakeDirectoryConfig {
        @Bean
        @Primary
        FakeUserDirectory fakeUserDirectory() {
            return new FakeUserDirectory();
        }

        @Bean
        @Primary
        RecordingNotificationSender recordingNotificationSender() {
            return new RecordingNotificationSender();
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected JsonMapper json;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected FakeUserDirectory directory;
    @Autowired protected UserDirectory activeDirectory;
    @Autowired protected RecordingNotificationSender notificationsSent;
    @Autowired protected com.suvadhari.familyapi.notification.NotificationOutboxDispatcher notificationDispatcher;

    @Value("${app.jwt.secret}") private String jwtSecret;
    @Value("${app.internal.api-key}") protected String internalApiKey;

    @BeforeEach
    void cleanDatabase() {
        // TRUNCATE also clears the append-only audit table (its trigger only blocks UPDATE / DELETE).
        jdbc.execute("TRUNCATE family_audit_events, family_invitations, family_relationships, family_members, "
                + "family_groups, notification_outbox CASCADE");
        directory.reset();
        notificationsSent.reset();
    }

    // --- people and tokens ----------------------------------------------------------------------

    /** A registered patient (exists in admin_api's directory) with a valid access token. */
    protected record Patient(DirectoryProfile profile, String token) {
        public UUID userId() {
            return profile.userId();
        }

        public String patientId() {
            return profile.patientId();
        }
    }

    private int patientSequence = 0;

    protected Patient patient(String firstName, String lastName, Gender gender) {
        String initials = ("" + firstName.charAt(0) + lastName.charAt(0)).toUpperCase();
        String patientId = initials + "1990" + String.format("%03d", 100 + patientSequence) + String.format("%03d", ++patientSequence) + "P";
        DirectoryProfile profile = directory.register(patientId, firstName, lastName, gender);
        return new Patient(profile, token(profile.userId(), firstName.toLowerCase(), "PATIENT"));
    }

    /** An access token as admin_api's TokenService issues it. */
    protected String token(UUID userId, String username, String role) {
        var key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("suvadhari").issuedAt(now).expiresAt(now.plusSeconds(900))
                .subject(userId.toString()).id(UUID.randomUUID().toString())
                .claim("userId", userId.toString()).claim("username", username).claim("role", role)
                .claim("token_type", "access")
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims))
                .getTokenValue();
    }

    // --- requests ---------------------------------------------------------------------------------

    protected ResultActions call(MockHttpServletRequestBuilder request, Patient as) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + as.token()));
    }

    protected ResultActions getAs(Patient as, String path, Object... vars) throws Exception {
        return call(get(path, vars), as);
    }

    protected ResultActions postAs(Patient as, Object body, String path, Object... vars) throws Exception {
        MockHttpServletRequestBuilder request = post(path, vars);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return call(request, as);
    }

    protected ResultActions putAs(Patient as, Object body, String path, Object... vars) throws Exception {
        return call(put(path, vars).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)), as);
    }

    protected ResultActions deleteAs(Patient as, String path, Object... vars) throws Exception {
        return call(delete(path, vars), as);
    }

    protected static String read(ResultActions result, String jsonPath) throws Exception {
        Object value = JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
        return value == null ? null : value.toString();
    }

    // --- building networks ------------------------------------------------------------------------

    /** Creates a network as {@code owner}; returns {groupId, ownerMemberId}. */
    protected UUID[] createGroup(Patient owner, String name) throws Exception {
        ResultActions result = postAs(owner, Map.of("familyName", name), "/api/family-groups").andExpect(status().isCreated());
        return new UUID[] {UUID.fromString(read(result, "$.id")), UUID.fromString(read(result, "$.myMemberId"))};
    }

    /** Adds "firstName, the {relation} of {relativeOf}"; returns the new member id. */
    protected UUID addRelative(Patient as, UUID groupId, String firstName, String relation, UUID relativeOf,
                               String parentageType) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", firstName);
        body.put("lastName", "Perera");
        body.put("relation", relation);
        body.put("relativeOfMemberId", relativeOf);
        if (parentageType != null) {
            body.put("parentageType", parentageType);
        }
        ResultActions result = postAs(as, body, "/api/family-groups/{id}/members", groupId).andExpect(status().isCreated());
        return UUID.fromString(read(result, "$.member.id"));
    }

    protected UUID addPerson(Patient as, UUID groupId, String firstName, String gender) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", firstName);
        if (gender != null) {
            body.put("gender", gender);
        }
        ResultActions result = postAs(as, body, "/api/family-groups/{id}/members", groupId).andExpect(status().isCreated());
        return UUID.fromString(read(result, "$.member.id"));
    }

    protected ResultActions relate(Patient as, UUID groupId, Map<String, Object> body) throws Exception {
        return postAs(as, body, "/api/family-groups/{id}/relationships", groupId);
    }

    /** Runs the outbox delivery once (the background job is off in tests); returns what reached notification_api. */
    protected java.util.List<RecordingNotificationSender.Delivery> deliverNotifications() {
        notificationDispatcher.dispatchDue();
        return notificationsSent.delivered();
    }

    protected long auditCount(UUID groupId, String action) {
        Long count = jdbc.queryForObject("select count(*) from family_audit_events where family_group_id = ? and action = ?",
                Long.class, groupId, action);
        return count == null ? 0 : count;
    }
}
