package com.suvadhari.adminapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.suvadhari.adminapi.entity.postgresql.UserAuth;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.model.RoleAssignmentStatus;
import com.suvadhari.adminapi.repository.UserAuthRepository;
import com.suvadhari.adminapi.repository.UserRoleRepository;
import com.suvadhari.adminapi.support.ApiTestSupport;

import jakarta.servlet.http.Cookie;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** Login by username or e-mail, JWT contents, refresh-token lifetime / rotation, role gating, password reset. */
class AuthFlowIntegrationTest extends ApiTestSupport {

    @Autowired UserAuthRepository userAuths;
    @Autowired UserRoleRepository userRoles;

    // ---------------------------------------------------------------------------------
    // Registration + single login by username OR e-mail
    // ---------------------------------------------------------------------------------

    @Test
    void registersWithUsername_thenLogsInWithUsernameOrEmail_andRoleComesFromDatabase() throws Exception {
        UUID userId = registerAndVerify("Nimal_P", "Nimal@Example.com", Role.PATIENT);

        UserAuth auth = userAuths.findByUsername("nimal_p").orElseThrow();
        assertThat(auth.getUserId()).isEqualTo(userId);
        assertThat(auth.getPasswordHash()).startsWith("$2a$12$").isNotEqualTo(PASSWORD);
        assertThat(jdbc.queryForObject("select email from users where user_id = ?", String.class, userId))
                .isEqualTo("nimal@example.com");
        assertThat(userRoles.findRoleNames(userId, RoleAssignmentStatus.ACTIVE)).containsExactly("PATIENT");

        // No role is sent: the backend finds it in user_roles.
        login("NIMAL_P", false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.username").value("nimal_p"))
                .andExpect(jsonPath("$.user.role").value("PATIENT"))
                .andExpect(jsonPath("$.user.firstName").value("Test"))
                .andExpect(jsonPath("$.user.profileId").value(Matchers.matchesPattern("^TU1990\\d{6}P$")))
                .andExpect(jsonPath("$.user.isFirstLogin").value(true));

        login("nimal@example.com", false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("PATIENT"))
                .andExpect(jsonPath("$.user.isFirstLogin").value(false));
    }

    @Test
    void accessTokenCarriesUserIdUsernameAndRole_andLastsFifteenMinutes() throws Exception {
        UUID userId = registerAndVerify("dr.silva", "silva@example.com", Role.DOCTOR);
        MvcResult result = login("dr.silva", false).andExpect(status().isOk()).andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
        Map<String, Object> claims = decodePayload(token);

        assertThat(claims).containsEntry("sub", userId.toString())
                .containsEntry("userId", userId.toString())
                .containsEntry("username", "dr.silva")
                .containsEntry("role", "DOCTOR")
                .containsEntry("iss", "suvadhari");
        long iat = ((Number) claims.get("iat")).longValue();
        long exp = ((Number) claims.get("exp")).longValue();
        assertThat(exp - iat).isEqualTo(Duration.ofMinutes(15).toSeconds());

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value("dr.silva"))
                .andExpect(jsonPath("$.user.role").value("DOCTOR"));
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameGenericError() throws Exception {
        registerAndVerify("kamal", "kamal@example.com", Role.PATIENT);
        mvc.perform(loginRequest("kamal", "Wrong!Pass1", false))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username/email or password"));
        mvc.perform(loginRequest("nobody", PASSWORD, false))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username/email or password"));
        mvc.perform(loginRequest("nobody@example.com", PASSWORD, false))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username/email or password"));
    }

    @Test
    void usernameAndEmailMustBeUnique() throws Exception {
        registerAndVerify("saman", "saman@example.com", Role.PATIENT);

        mvc.perform(registerRequest("SAMAN", "other@example.com", Role.PATIENT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This username is already taken. Please choose another one."));
        mvc.perform(registerRequest("someone.else", "Saman@Example.com", Role.DOCTOR))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists. Try logging in instead."));
    }

    @Test
    void rejectsInvalidUsernames() throws Exception {
        mvc.perform(registerRequest("a@b", "x@example.com", Role.PATIENT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists());
    }

    @Test
    void suspendedAccountsCannotSignIn() throws Exception {
        UUID userId = registerAndVerify("paused", "paused@example.com", Role.PATIENT);
        jdbc.update("update users set user_status = 'SUSPENDED' where user_id = ?", userId);
        login("paused", false).andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------------------
    // Refresh tokens: stored in user_auth, 1 h vs 30 days, rotation, logout
    // ---------------------------------------------------------------------------------

    @Test
    void withoutRememberMe_refreshTokenLastsOneHourAndCookieIsSessionOnly() throws Exception {
        registerAndVerify("ruwan", "ruwan@example.com", Role.PHARMACY);
        Instant before = Instant.now();
        MvcResult result = login("ruwan", false).andExpect(status().isOk()).andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("suvadhari_refresh=", "HttpOnly", "Path=/api/auth", "SameSite=Lax")
                .doesNotContain("Max-Age");

        UserAuth auth = userAuths.findByUsername("ruwan").orElseThrow();
        assertThat(auth.isRefreshTokenRememberMe()).isFalse();
        assertThat(auth.getRefreshTokenHash()).hasSize(64).isNotEqualTo(cookieValue(result));
        assertThat(auth.getRefreshTokenExpiresAt()).isCloseTo(before.plus(Duration.ofHours(1)), within(30, ChronoUnit.SECONDS));
    }

    @Test
    void withRememberMe_refreshTokenLastsThirtyDays() throws Exception {
        registerAndVerify("anoma", "anoma@example.com", Role.ADMIN);
        Instant before = Instant.now();
        MvcResult result = login("anoma", true).andExpect(status().isOk()).andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("HttpOnly").containsPattern("Max-Age=25919\\d\\d");

        UserAuth auth = userAuths.findByUsername("anoma").orElseThrow();
        assertThat(auth.isRefreshTokenRememberMe()).isTrue();
        assertThat(auth.getRefreshTokenExpiresAt()).isCloseTo(before.plus(Duration.ofDays(30)), within(30, ChronoUnit.SECONDS));
    }

    @Test
    void refreshRotatesTheToken_andTheOldOneStopsWorking() throws Exception {
        registerAndVerify("chamari", "chamari@example.com", Role.PATIENT);
        MvcResult loginResult = login("chamari", true).andExpect(status().isOk()).andReturn();
        String firstToken = cookieValue(loginResult);
        String firstHash = userAuths.findByUsername("chamari").orElseThrow().getRefreshTokenHash();

        MvcResult refreshed = mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", firstToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("PATIENT"))
                .andReturn();
        String secondToken = cookieValue(refreshed);
        assertThat(secondToken).isNotEqualTo(firstToken);
        assertThat(refreshed.getResponse().getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age"); // still remembered
        assertThat(userAuths.findByUsername("chamari").orElseThrow().getRefreshTokenHash()).isNotEqualTo(firstHash);

        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", firstToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, Matchers.containsString("Max-Age=0")));
        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", secondToken)))
                .andExpect(status().isOk());
    }

    @Test
    void expiredRefreshTokenIsRejected() throws Exception {
        registerAndVerify("expired.user", "expired@example.com", Role.PATIENT);
        String token = cookieValue(login("expired.user", false).andReturn());
        jdbc.update("update user_auth set refresh_token_expires_at = now() - interval '1 minute' where user_name = ?",
                "expired.user");

        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", token)))
                .andExpect(status().isUnauthorized());
        assertThat(userAuths.findByUsername("expired.user").orElseThrow().getRefreshTokenHash()).isNull();
    }

    @Test
    void logoutClearsTheStoredTokenAndTheCookie() throws Exception {
        registerAndVerify("logout.me", "logout@example.com", Role.PATIENT);
        String token = cookieValue(login("logout.me", true).andReturn());

        mvc.perform(post("/api/auth/logout").cookie(new Cookie("suvadhari_refresh", token)))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, Matchers.containsString("Max-Age=0")));
        assertThat(userAuths.findByUsername("logout.me").orElseThrow().getRefreshTokenHash()).isNull();
        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", token)))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------------------------
    // Role-based access
    // ---------------------------------------------------------------------------------

    @Test
    void rolesGateTheApi() throws Exception {
        registerAndVerify("patient.one", "p1@example.com", Role.PATIENT);
        String patientToken = accessToken("patient.one");
        registerAndVerify("site.admin", "admin@example.com", Role.ADMIN);
        String adminToken = accessToken("site.admin");

        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(patientToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("PATIENT"))
                .andExpect(jsonPath("$[1].role").value("ADMIN"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].nationalIdEncrypted").doesNotExist());
        mvc.perform(get("/api/doctor/anything").header(HttpHeaders.AUTHORIZATION, bearer(patientToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void tamperedOrGarbageTokensAreRejected() throws Exception {
        registerAndVerify("tamper", "tamper@example.com", Role.PATIENT);
        String token = accessToken("tamper");
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                new String(Base64.getUrlDecoder().decode(parts[1])).replace("PATIENT", "ADMIN").getBytes());
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        mvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(forged)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, Matchers.containsString("invalid_token")));
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staleBearerHeaderDoesNotBlockLogin() throws Exception {
        registerAndVerify("stale", "stale@example.com", Role.PATIENT);
        mvc.perform(loginRequest("stale", PASSWORD, false).header(HttpHeaders.AUTHORIZATION, "Bearer expired.or.bad"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------------------------
    // Verification codes and password reset
    // ---------------------------------------------------------------------------------

    @Test
    void verificationCodeIsBurnedAfterFiveWrongAttempts() throws Exception {
        String code = startRegistration("guess", "guess@example.com", Role.PATIENT);
        String wrong = code.equals("111111") ? "222222" : "111111";
        for (int i = 0; i < 4; i++) {
            verifyRequest(wrong).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Incorrect code. Please check the code and try again."));
        }
        verifyRequest(wrong).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Too many incorrect attempts. Please request a new code."));
        verifyRequest(code).andExpect(status().isBadRequest()); // even the right code is now dead
        assertThat(userAuths.existsByUsername("guess")).isFalse();
    }

    @Test
    void passwordResetChangesPasswordAndEndsTheSession() throws Exception {
        registerAndVerify("forgetful", "forgetful@example.com", Role.PATIENT);
        String refresh = cookieValue(login("forgetful", true).andReturn());

        mvc.perform(post("/api/auth/password/forgot").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"forgetful@example.com\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendPasswordResetCode(eq("forgetful@example.com"), eq("Test"), code.capture());

        mvc.perform(post("/api/auth/password/verify-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"forgetful@example.com\",\"code\":\"" + code.getValue() + "\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/password/reset").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"forgetful@example.com\",\"code\":\"" + code.getValue()
                                + "\",\"newPassword\":\"N3w!Password\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/auth/refresh").cookie(new Cookie("suvadhari_refresh", refresh)))
                .andExpect(status().isUnauthorized());
        mvc.perform(loginRequest("forgetful", PASSWORD, false)).andExpect(status().isUnauthorized());
        mvc.perform(loginRequest("forgetful", "N3w!Password", false)).andExpect(status().isOk());
        assertThat(userAuths.findByUsername("forgetful").orElseThrow().getPasswordChangedAt()).isNotNull();
    }

    @Test
    void forgotPasswordDoesNotRevealWhetherAnEmailIsRegistered() throws Exception {
        mvc.perform(post("/api/auth/password/forgot").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ghost@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account exists for this email, a password reset code has been sent."));
        verify(mailService, never()).sendPasswordResetCode(any(), any(), any());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> decodePayload(String jwt) {
        String payload = new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]));
        return json.readValue(payload, Map.class);
    }
}
