package com.suvadhari.adminapi.internal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.support.ApiTestSupport;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The read-only patient directory family_api uses (see family_api AdminApiUserDirectory). */
class InternalDirectoryIntegrationTest extends ApiTestSupport {

    private static final String KEY_HEADER = "X-Internal-Api-Key";

    @Value("${app.internal.api-key}") String internalKey;

    private String patientIdOf(UUID userId) {
        return jdbc.queryForObject("select patient_id from patient_profiles where user_id = ?", String.class, userId);
    }

    private MockHttpServletRequestBuilder lookup(Object... userIds) {
        return post("/internal/directory/users/lookup").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("userIds", userIds)));
    }

    @Test
    void returnsOnlyMinimalProfilesOfPatients() throws Exception {
        UUID patient = registerAndVerify("amali", "amali@example.com", Role.PATIENT);
        UUID doctor = registerAndVerify("drkamal", "drkamal@example.com", Role.DOCTOR);
        String patientId = patientIdOf(patient);

        mvc.perform(lookup(patient, doctor, UUID.randomUUID()).header(KEY_HEADER, internalKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))   // not the doctor, not the unknown id
                .andExpect(jsonPath("$[0].userId").value(patient.toString()))
                .andExpect(jsonPath("$[0].patientId").value(patientId))
                .andExpect(jsonPath("$[0].firstName").value("Test"))
                .andExpect(jsonPath("$[0].lastName").value("User"))
                .andExpect(jsonPath("$[0].gender").value("FEMALE"))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phoneNumber").doesNotExist())
                .andExpect(jsonPath("$[0].dateOfBirth").doesNotExist())
                .andExpect(jsonPath("$[0].nationalId").doesNotExist());

        mvc.perform(get("/internal/directory/patients/{id}", patientId.toLowerCase()).header(KEY_HEADER, internalKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(patient.toString()));
        mvc.perform(get("/internal/directory/patients/{id}", "ZZ1990999999P").header(KEY_HEADER, internalKey))
                .andExpect(status().isNotFound());
    }

    @Test
    void needsTheServiceKey_aUserTokenIsNotEnough() throws Exception {
        registerAndVerify("amali", "amali@example.com", Role.PATIENT);
        String token = accessToken("amali");

        mvc.perform(lookup(UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(lookup(UUID.randomUUID()).header(KEY_HEADER, "wrong-key")).andExpect(status().isUnauthorized());
        mvc.perform(lookup(UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/directory/patients/{id}", "AU1990000001P").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
        // ...and the key opens nothing outside /internal.
        mvc.perform(get("/api/patient/dashboard").header(KEY_HEADER, internalKey)).andExpect(status().isUnauthorized());
    }

    @Test
    void lookupSizeIsBounded() throws Exception {
        Object[] tooMany = new Object[501];
        for (int i = 0; i < tooMany.length; i++) {
            tooMany[i] = UUID.randomUUID();
        }
        mvc.perform(lookup(tooMany).header(KEY_HEADER, internalKey)).andExpect(status().isBadRequest());
        mvc.perform(lookup().header(KEY_HEADER, internalKey)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }
}
