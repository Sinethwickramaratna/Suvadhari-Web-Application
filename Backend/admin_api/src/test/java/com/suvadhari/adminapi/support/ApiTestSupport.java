package com.suvadhari.adminapi.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.service.FamilyNetworkService;
import com.suvadhari.adminapi.service.MailService;
import com.suvadhari.adminapi.service.PatientObservationService;
import com.suvadhari.adminapi.service.PharmacyProfileService;

import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tools.jackson.databind.json.JsonMapper;

/**
 * Full application against the embedded PostgreSQL (real Flyway schema, seeded hospitals).
 * Mail and every MongoDB-facing service are mocks, so no MongoDB or SMTP server is needed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport extends EmbeddedPostgresSupport {

    protected static final String PASSWORD = "Str0ng!Pass";

    @Autowired protected MockMvc mvc;
    @Autowired protected JsonMapper json;
    @Autowired protected JdbcTemplate jdbc;

    @MockitoBean protected MailService mailService;
    @MockitoBean protected PatientObservationService observationService;
    @MockitoBean protected PharmacyProfileService pharmacyService;
    @MockitoBean protected FamilyNetworkService familyNetworkService;

    private String lastRegistrationEmail;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("delete from verification_codes");
        jdbc.update("delete from pending_registrations");
        jdbc.update("delete from users"); // cascades to user_auth, user_roles and the role profiles
        jdbc.update("delete from hospitals where hospital_name like 'Test %'");
    }

    // --- reference data ------------------------------------------------------------------

    protected UUID hospitalId(String name) {
        return jdbc.queryForObject("select hospital_id from hospitals where hospital_name = ?", UUID.class, name);
    }

    protected UUID specialityId(String name) {
        return jdbc.queryForObject("select speciality_id from specialities where speciality_name = ?", UUID.class, name);
    }

    protected UUID hospitalRoleId(String name) {
        return jdbc.queryForObject("select hospital_role_id from hospital_roles where role_name = ?", UUID.class, name);
    }

    protected UUID allergyTypeId(String name) {
        return jdbc.queryForObject("select allergy_type_id from allergy_types where type_name = ?", UUID.class, name);
    }

    protected UUID conditionTypeId(String name) {
        return jdbc.queryForObject("select condition_type_id from medical_condition_types where type_name = ?",
                UUID.class, name);
    }

    protected UUID userIdOf(String username) {
        return jdbc.queryForObject("select user_id from user_auth where user_name = ?", UUID.class, username);
    }

    // --- sign-up ---------------------------------------------------------------------------

    /** A valid sign-up body for the role; tests override fields with {@code body.put}. */
    protected Map<String, Object> registrationBody(String username, String email, Role role) {
        Map<String, Object> body = new HashMap<>();
        body.put("role", role.displayName());
        body.put("username", username);
        body.put("email", email);
        body.put("password", PASSWORD);
        body.put("firstName", "Test");
        body.put("lastName", "User");
        body.put("legalFullName", "Test Example User");
        body.put("phoneNumber", "+94 71 000 0000");
        body.put("gender", "Female");
        body.put("dateOfBirth", "1990-04-12");
        body.put("nationalId", "199012345678");
        body.put("residentialAddress", "1 Galle Road, Colombo 03");
        body.put("provinceId", 1);  // Western Province
        body.put("districtId", 11); // Colombo
        switch (role) {
            case PATIENT -> {
                body.put("weight", 60.5);
                body.put("bloodType", "O+");
                body.put("medicalEntries", List.of(
                        Map.of("kind", "ALLERGY", "typeId", allergyTypeId("Drug / Medication"), "name", "Penicillin"),
                        Map.of("kind", "MEDICAL_CONDITION",
                                "typeId", conditionTypeId("Respiratory (lungs and breathing)"), "name", "Asthma")));
            }
            case DOCTOR -> {
                body.put("medicalLicenseId", "SLMC-" + username);
                body.put("specialityId", specialityId("Cardiology"));
                body.put("currentPosition", "Consultant Cardiologist");
                body.put("hospitalIds", List.of(hospitalId("National Hospital of Sri Lanka"),
                        hospitalId("Teaching Hospital Kandy")));
            }
            case ADMIN -> {
                body.put("hospitalId", hospitalId("National Hospital of Sri Lanka"));
                body.put("staffId", "ST-" + username);
                body.put("hospitalRoleId", hospitalRoleId("Hospital Administrator"));
            }
            case PHARMACY -> {
                body.put("pharmacyName", "City Pharmacy");
                body.put("pharmacyLicenseNumber", "PH-" + username);
            }
        }
        return body;
    }

    protected MockHttpServletRequestBuilder registerRequest(Map<String, Object> body) {
        return post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    protected MockHttpServletRequestBuilder registerRequest(String username, String email, Role role) {
        return registerRequest(registrationBody(username, email, role));
    }

    /** Step 1 only; returns the e-mailed code. */
    protected String startRegistration(Map<String, Object> body) throws Exception {
        mvc.perform(registerRequest(body)).andExpect(status().isAccepted());
        String email = ((String) body.get("email")).toLowerCase();
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendRegistrationCode(eq(email), anyString(), anyString(), code.capture());
        Mockito.clearInvocations(mailService);
        lastRegistrationEmail = email;
        return code.getValue();
    }

    protected String startRegistration(String username, String email, Role role) throws Exception {
        return startRegistration(registrationBody(username, email, role));
    }

    protected ResultActions verifyRequest(String code) throws Exception {
        return mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + lastRegistrationEmail + "\",\"code\":\"" + code + "\"}"));
    }

    /** Both steps; returns the new user id. */
    protected UUID registerAndVerify(Map<String, Object> body) throws Exception {
        String code = startRegistration(body);
        verifyRequest(code).andExpect(status().isCreated());
        return userIdOf(((String) body.get("username")).toLowerCase());
    }

    protected UUID registerAndVerify(String username, String email, Role role) throws Exception {
        return registerAndVerify(registrationBody(username, email, role));
    }

    // --- sessions -----------------------------------------------------------------------------

    protected ResultActions login(String identifier, boolean rememberMe) throws Exception {
        return mvc.perform(loginRequest(identifier, PASSWORD, rememberMe));
    }

    protected MockHttpServletRequestBuilder loginRequest(String identifier, String password, boolean rememberMe) {
        return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("identifier", identifier, "password", password, "rememberMe", rememberMe)));
    }

    protected String accessToken(String identifier) throws Exception {
        MvcResult result = login(identifier, false).andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected static String cookieValue(MvcResult result) {
        String header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header).startsWith("suvadhari_refresh=");
        return header.substring("suvadhari_refresh=".length(), header.indexOf(';'));
    }
}
