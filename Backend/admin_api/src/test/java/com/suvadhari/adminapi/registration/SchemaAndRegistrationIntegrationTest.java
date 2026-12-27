package com.suvadhari.adminapi.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.adminapi.common.crypto.NationalIdCipher;
import com.suvadhari.adminapi.common.error.ApiException;
import com.suvadhari.adminapi.entity.mongodb.FamilyNetwork;
import com.suvadhari.adminapi.entity.mongodb.PatientObservation;
import com.suvadhari.adminapi.model.MedicalEntryKind;
import com.suvadhari.adminapi.model.Role;
import com.suvadhari.adminapi.service.PatientObservationService.NewEntry;
import com.suvadhari.adminapi.support.ApiTestSupport;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** The PostgreSQL schema behind sign-up: patient IDs, role profiles, encryption, auditing, reference data. */
class SchemaAndRegistrationIntegrationTest extends ApiTestSupport {

    @Autowired NationalIdCipher nationalIdCipher;

    // ---------------------------------------------------------------------------------
    // Patient ID
    // ---------------------------------------------------------------------------------

    @Test
    void patientIdIsInitialsYearDaysAndSequence_andGenderIsIgnored() throws Exception {
        LocalDate dob = LocalDate.of(1995, 6, 1);
        long days = ChronoUnit.DAYS.between(dob, LocalDate.now(ZoneId.of("Asia/Colombo"))) % 1000;
        String prefix = "AP1995" + String.format("%03d", days);

        Map<String, Object> amaya = patient("amaya", "amaya@example.com", "Amaya", "Perera", "1995-06-01", "Female");
        Map<String, Object> asanka = patient("asanka", "asanka@example.com", "asanka", "peiris", "1995-06-01", "Male");
        Map<String, Object> kasun = patient("kasun", "kasun@example.com", "Kasun", "Silva", "1995-06-01", "Male");

        UUID first = registerAndVerify(amaya);
        UUID second = registerAndVerify(asanka);   // same 9-character prefix, other gender
        UUID third = registerAndVerify(kasun);     // different initials

        assertThat(patientIdOf(first)).isEqualTo(prefix + "001P");
        assertThat(patientIdOf(second)).isEqualTo(prefix + "002P");
        assertThat(patientIdOf(third)).isEqualTo("KS1995" + String.format("%03d", days) + "001P");

        // After a deletion the count drops (only ...002P is left), so count + 1 = 002 is in use:
        // the generator moves on to the next free number instead of failing or reusing.
        jdbc.update("delete from users where user_id = ?", first);
        UUID fourth = registerAndVerify(patient("amara", "amara@example.com", "Amara", "Pathirana", "1995-06-01", "Other"));
        assertThat(patientIdOf(fourth)).isEqualTo(prefix + "003P");
        UUID fifth = registerAndVerify(patient("anoj", "anoj@example.com", "Anoj", "Prasad", "1995-06-01", "Male"));
        assertThat(patientIdOf(fifth)).isEqualTo(prefix + "004P");
    }

    @Test
    void concurrentRegistrationsWithTheSamePrefixGetDifferentIds() throws Exception {
        int n = 4;
        List<String> codes = new java.util.ArrayList<>();
        List<String> emails = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            String email = "twin" + i + "@example.com";
            codes.add(startRegistration(patient("twin" + i, email, "Tharu", "Perera", "2001-03-03", "Female")));
            emails.add(email);
        }
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(n);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        List<java.util.concurrent.Future<Integer>> results = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            int k = i;
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                                .content("{\"email\":\"" + emails.get(k) + "\",\"code\":\"" + codes.get(k) + "\"}"))
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        for (java.util.concurrent.Future<Integer> r : results) {
            assertThat(r.get(60, java.util.concurrent.TimeUnit.SECONDS)).isEqualTo(201);
        }
        pool.shutdown();
        List<String> ids = jdbc.queryForList(
                "select patient_id from patient_profiles where patient_id like 'TP2001%' order by patient_id", String.class);
        assertThat(ids).hasSize(n).doesNotHaveDuplicates();
        assertThat(ids).extracting(id -> id.substring(9, 12)).containsExactly("001", "002", "003", "004");
    }

    @Test
    void patientObservationsAreWrittenToMongoWithResolvedCategories() throws Exception {
        UUID userId = registerAndVerify("obs.patient", "obs@example.com", Role.PATIENT);
        String patientId = patientIdOf(userId);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<NewEntry>> entries = ArgumentCaptor.forClass(List.class);
        verify(observationService).createForNewPatient(eq(patientId), eq(userId), eq(60.5), isNull(), eq("O+"),
                entries.capture());
        assertThat(entries.getValue()).extracting(NewEntry::kind, NewEntry::typeName, NewEntry::name).containsExactly(
                org.assertj.core.groups.Tuple.tuple(MedicalEntryKind.ALLERGY, "Drug / Medication", "Penicillin"),
                org.assertj.core.groups.Tuple.tuple(MedicalEntryKind.MEDICAL_CONDITION,
                        "Respiratory (lungs and breathing)", "Asthma"));
    }

    @Test
    void emailCanBeCorrectedBeforeVerification_keepingTheOtherDetails() throws Exception {
        String oldCode = startRegistration("typo.patient", "tpyo@example.com", Role.PATIENT);
        UUID registrationId = pendingIdOf("typo.patient");

        changeEmail(registrationId, "Typo@Example.com")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("typo@example.com"));
        ArgumentCaptor<String> newCode = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendRegistrationCode(eq("typo@example.com"), eq("Test"), any(), newCode.capture());

        verifyCode("tpyo@example.com", oldCode).andExpect(status().isBadRequest());
        verifyCode("typo@example.com", newCode.getValue()).andExpect(status().isCreated());
        assertThat(jdbc.queryForObject("select email from users where user_id = ?", String.class,
                userIdOf("typo.patient"))).isEqualTo("typo@example.com");
    }

    @Test
    void emailChangeNeedsTheRegistrationId_andAFreeAddress() throws Exception {
        registerAndVerify("taken", "taken@example.com", Role.PATIENT);
        startRegistration("changer", "changer@example.com", Role.PATIENT);

        changeEmail(UUID.randomUUID(), "attacker@example.com").andExpect(status().isBadRequest());
        changeEmail(pendingIdOf("changer"), "taken@example.com").andExpect(status().isConflict());
        changeEmail(pendingIdOf("changer"), "not-an-email").andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select email from pending_registrations", String.class))
                .isEqualTo("changer@example.com");
    }

    @Test
    void ifTheNewCodeCannotBeSent_theOldEmailAndCodeStillWork() throws Exception {
        String code = startRegistration("mail.down", "mail.down@example.com", Role.PATIENT);
        doThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "mail down"))
                .when(mailService).sendRegistrationCode(eq("new@example.com"), any(), any(), any());

        changeEmail(pendingIdOf("mail.down"), "new@example.com").andExpect(status().isServiceUnavailable());
        verifyCode("mail.down@example.com", code).andExpect(status().isCreated());
    }

    private UUID pendingIdOf(String username) {
        return jdbc.queryForObject("select pending_registration_id from pending_registrations where user_name = ?",
                UUID.class, username);
    }

    private ResultActions changeEmail(UUID registrationId, String newEmail) throws Exception {
        return mvc.perform(post("/api/auth/register/change-email").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("registrationId", registrationId, "newEmail", newEmail))));
    }

    private ResultActions verifyCode(String email, String code) throws Exception {
        return mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "code", code))));
    }

    @Test
    void unknownAllergyTypeIsRejectedAtSignUp() throws Exception {
        Map<String, Object> body = registrationBody("bad.entry", "bad.entry@example.com", Role.PATIENT);
        body.put("medicalEntries", List.of(Map.of("kind", "ALLERGY",
                "typeId", conditionTypeId("Mental health"), "name", "Something")));
        mvc.perform(registerRequest(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please choose a valid allergy type"));
    }

    @Test
    void ifMongoFailsNothingIsLeftInPostgres_andTheMongoWriteIsUndone() throws Exception {
        doThrow(new IllegalStateException("MongoDB is down"))
                .when(observationService).createForNewPatient(any(), any(), any(), any(), any(), anyList());
        String code = startRegistration("mongo.down", "mongo.down@example.com", Role.PATIENT);
        verifyRequest(code).andExpect(status().isInternalServerError());

        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from patient_profiles", Integer.class)).isZero();
        verify(observationService).delete(org.mockito.ArgumentMatchers.matches("^TU1990\\d{6}P$"));
    }

    // ---------------------------------------------------------------------------------
    // Doctors, staff, pharmacies
    // ---------------------------------------------------------------------------------

    @Test
    void doctorGetsAProfileAndOneDoctorHospitalRowPerSelectedHospital() throws Exception {
        UUID userId = registerAndVerify("dr.perera", "dr.perera@example.com", Role.DOCTOR);

        Map<String, Object> doctor = jdbc.queryForMap(
                "select d.doctor_id, d.medical_license_id, s.speciality_name, d.current_position, d.verification_status "
                        + "from doctor_profiles d join specialities s using (speciality_id) where d.user_id = ?", userId);
        assertThat(doctor).containsEntry("medical_license_id", "SLMC-dr.perera")
                .containsEntry("speciality_name", "Cardiology")
                .containsEntry("current_position", "Consultant Cardiologist")
                .containsEntry("verification_status", "PENDING");

        List<Map<String, Object>> links = jdbc.queryForList(
                "select h.hospital_name, dh.position, dh.employment_status, dh.start_date, dh.end_date, dh.department_id "
                        + "from doctor_hospitals dh join hospitals h using (hospital_id) where dh.doctor_id = ? "
                        + "order by h.hospital_name", doctor.get("doctor_id"));
        assertThat(links).hasSize(2);
        assertThat(links).extracting(r -> r.get("hospital_name"))
                .containsExactly("National Hospital of Sri Lanka", "Teaching Hospital Kandy");
        assertThat(links).allSatisfy(r -> {
            assertThat(r.get("position")).isEqualTo("Consultant Cardiologist");
            assertThat(r.get("employment_status")).isEqualTo("ACTIVE");
            assertThat(r.get("end_date")).isNull();
            assertThat(r.get("start_date")).isNotNull();
        });

        // the licence is unique
        Map<String, Object> again = registrationBody("dr.other", "dr.other@example.com", Role.DOCTOR);
        again.put("medicalLicenseId", "SLMC-dr.perera");
        mvc.perform(registerRequest(again)).andExpect(status().isConflict());
    }

    @Test
    void doctorMustChooseAtLeastOneRealHospital() throws Exception {
        Map<String, Object> none = registrationBody("dr.none", "dr.none@example.com", Role.DOCTOR);
        none.put("hospitalIds", List.of());
        mvc.perform(registerRequest(none)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(Matchers.containsString("hospital")));

        Map<String, Object> fake = registrationBody("dr.fake", "dr.fake@example.com", Role.DOCTOR);
        fake.put("hospitalIds", List.of(UUID.randomUUID()));
        mvc.perform(registerRequest(fake)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please choose hospitals from the list"));
    }

    @Test
    void hospitalStaffGetAStaffProfile_andStaffIdIsUniquePerHospital() throws Exception {
        UUID userId = registerAndVerify("staff.one", "staff.one@example.com", Role.ADMIN);
        Map<String, Object> staff = jdbc.queryForMap(
                "select sp.staff_id, h.hospital_name, r.role_name from hospital_staff_profiles sp "
                        + "join hospitals h using (hospital_id) join hospital_roles r using (hospital_role_id) "
                        + "where sp.user_id = ?", userId);
        assertThat(staff).containsEntry("staff_id", "ST-staff.one")
                .containsEntry("hospital_name", "National Hospital of Sri Lanka")
                .containsEntry("role_name", "Hospital Administrator");

        Map<String, Object> clash = registrationBody("staff.two", "staff.two@example.com", Role.ADMIN);
        clash.put("staffId", "ST-staff.one");
        mvc.perform(registerRequest(clash)).andExpect(status().isConflict());
    }

    @Test
    void pharmacyDetailsGoToMongo() throws Exception {
        UUID userId = registerAndVerify("city.pharmacy", "pharmacy@example.com", Role.PHARMACY);
        verify(pharmacyService).create(userId, "City Pharmacy", "PH-city.pharmacy");
        login("city.pharmacy", false).andExpect(jsonPath("$.user.profileId").value(userId.toString()));
    }

    // ---------------------------------------------------------------------------------
    // users table: encryption, reference data, auditing
    // ---------------------------------------------------------------------------------

    @Test
    void nationalIdIsStoredEncrypted_beforeAndAfterVerification() throws Exception {
        Map<String, Object> body = registrationBody("nic.check", "nic@example.com", Role.PATIENT);
        body.put("nationalId", "851234567v");
        String code = startRegistration(body);
        String pending = jdbc.queryForObject("select profile_data::text from pending_registrations where email = ?",
                String.class, "nic@example.com");
        assertThat(pending).doesNotContain("851234567").contains("v1:");

        verifyRequest(code).andExpect(status().isCreated());
        UUID userId = userIdOf("nic.check");
        String stored = jdbc.queryForObject("select national_id_encrypted from users where user_id = ?", String.class, userId);
        assertThat(stored).startsWith("v1:").doesNotContain("851234567");
        assertThat(nationalIdCipher.decrypt(stored)).isEqualTo("851234567V");
        assertThat(nationalIdCipher.encrypt("851234567V")).isNotEqualTo(stored); // random IV each time
    }

    @Test
    void invalidNicIsRejected() throws Exception {
        Map<String, Object> body = registrationBody("nic.bad", "nic.bad@example.com", Role.PATIENT);
        body.put("nationalId", "12345");
        mvc.perform(registerRequest(body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nationalId").exists());
    }

    @Test
    void districtMustBelongToTheProvince() throws Exception {
        Map<String, Object> body = registrationBody("wrong.district", "wd@example.com", Role.PATIENT);
        body.put("provinceId", 2);  // Central
        body.put("districtId", 11); // Colombo (Western)
        mvc.perform(registerRequest(body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The selected district is not in the selected province"));
    }

    @Test
    void auditColumnsRecordWhoWroteEachRow() throws Exception {
        UUID userId = registerAndVerify("audited", "audited@example.com", Role.PATIENT);
        for (String table : List.of("users", "user_auth", "user_roles", "patient_profiles")) {
            Map<String, Object> row = jdbc.queryForMap(
                    "select created_at, updated_at, created_by, updated_by from " + table + " where user_id = ?", userId);
            assertThat(row.get("created_by")).as(table + ".created_by").isEqualTo(userId);
            assertThat(row.get("updated_by")).as(table + ".updated_by").isEqualTo(userId);
            assertThat(row.get("created_at")).as(table + ".created_at").isNotNull();
        }
        // seeded reference data is written by the system
        assertThat(jdbc.queryForObject("select count(*) from hospitals where created_by is not null", Integer.class)).isZero();

        Instant before = jdbc.queryForObject("select updated_at from user_auth where user_id = ?", java.sql.Timestamp.class, userId)
                .toInstant();
        Thread.sleep(5);
        login("audited", false);
        Map<String, Object> auth = jdbc.queryForMap("select updated_at, updated_by from user_auth where user_id = ?", userId);
        assertThat(auth.get("updated_by")).isEqualTo(userId);
        assertThat(((java.sql.Timestamp) auth.get("updated_at")).toInstant()).isAfter(before);
    }

    @Test
    void referenceDataAndHospitalsArePublic() throws Exception {
        mvc.perform(get("/api/reference-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provinces.length()").value(9))
                .andExpect(jsonPath("$.provinces[0].name").value("Western Province"))
                .andExpect(jsonPath("$.provinces[0].districts[*].name",
                        Matchers.containsInAnyOrder("Colombo", "Gampaha", "Kalutara")))
                .andExpect(jsonPath("$.provinces[*].districts[*]", Matchers.hasSize(25)))
                .andExpect(jsonPath("$.specialities[*].name", Matchers.hasItem("Cardiology")))
                .andExpect(jsonPath("$.allergyTypes[*].name", Matchers.hasItem("Food")))
                .andExpect(jsonPath("$.medicalConditionTypes.length()").value(14))
                .andExpect(jsonPath("$.bloodTypes.length()").value(8));

        mvc.perform(get("/api/hospital/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(51))
                .andExpect(jsonPath("$[?(@.name == 'Teaching Hospital Jaffna')].district").value("Jaffna"))
                .andExpect(jsonPath("$[?(@.name == 'Teaching Hospital Jaffna')].province").value("Northern Province"))
                .andExpect(jsonPath("$[?(@.name == 'Teaching Hospital Jaffna')].latitude").value(9.6615))
                .andExpect(jsonPath("$[?(@.name == 'Teaching Hospital Jaffna')].longitude").value(80.0185));
        assertThat(jdbc.queryForObject("select count(*) from hospitals where latitude is null or longitude is null",
                Integer.class)).isZero();
    }

    @Test
    void onlyAdminsCanAddHospitals_withCoordinates() throws Exception {
        registerAndVerify("hosp.admin", "hosp.admin@example.com", Role.ADMIN);
        registerAndVerify("hosp.patient", "hosp.patient@example.com", Role.PATIENT);
        String body = json.writeValueAsString(Map.of("name", "Test Base Hospital", "address", "Main Street, Horana",
                "provinceId", 1, "districtId", 13, "phoneNumber", "+94 34 2261261", "email", "Test@Hospital.lk",
                "latitude", 6.7159, "longitude", 80.0626));

        mvc.perform(post("/api/hospital").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken("hosp.patient"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/hospital").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken("hosp.admin"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.district").value("Kalutara"))
                .andExpect(jsonPath("$.email").value("test@hospital.lk"))
                .andExpect(jsonPath("$.latitude").value(6.7159));

        String badLatitude = body.replace("6.7159", "96.5");
        mvc.perform(post("/api/hospital").contentType(MediaType.APPLICATION_JSON).content(badLatitude)
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken("hosp.admin"))))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------------------------
    // Patient portal on the new schema
    // ---------------------------------------------------------------------------------

    @Test
    void dashboardCombinesPostgresIdentityWithLatestMongoReadings() throws Exception {
        UUID userId = registerAndVerify("dash", "dash@example.com", Role.PATIENT);
        String patientId = patientIdOf(userId);
        PatientObservation doc = new PatientObservation(patientId, userId);
        Instant now = Instant.now();
        doc.addWeight(new PatientObservation.Measurement("w1", 70.0, "kg", now.minusSeconds(86400), now, userId));
        doc.addWeight(new PatientObservation.Measurement("w2", 68.5, "kg", now, now, userId));
        doc.setBloodType("B+");
        when(observationService.find(patientId)).thenReturn(Optional.of(doc));

        mvc.perform(get("/api/patient/dashboard").header(HttpHeaders.AUTHORIZATION, bearer(accessToken("dash"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patient.patientId").value(patientId))
                .andExpect(jsonPath("$.patient.name").value("Test User"))
                .andExpect(jsonPath("$.patient.weight").value(68.5))
                .andExpect(jsonPath("$.patient.height").doesNotExist())
                .andExpect(jsonPath("$.patient.bloodType").value("B+"));
    }

    @Test
    void familySearchFindsOtherPatientsByNameOrPatientId_andAddStoresTheLink() throws Exception {
        UUID me = registerAndVerify(patient("me.patient", "me@example.com", "Nadeesha", "Fernando", "1988-02-03", "Female"));
        UUID mum = registerAndVerify(patient("mum.patient", "mum@example.com", "Kumari", "Fernando", "1960-09-09", "Female"));
        String mumId = patientIdOf(mum);
        String token = accessToken("me.patient");

        mvc.perform(get("/api/patient/family/search").param("query", "fernan")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))   // never yourself
                .andExpect(jsonPath("$[0].patientId").value(mumId));
        mvc.perform(get("/api/patient/family/search").param("query", mumId.toLowerCase())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(jsonPath("$[0].firstName").value("Kumari"));
        mvc.perform(get("/api/patient/family/search").param("query", "%")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(jsonPath("$.length()").value(0));  // wildcards are literal

        mvc.perform(post("/api/patient/family/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"" + mumId + "\",\"relationship\":\"Mother\"}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isCreated());
        ArgumentCaptor<FamilyNetwork> saved = ArgumentCaptor.forClass(FamilyNetwork.class);
        verify(familyNetworkService).save(saved.capture());
        assertThat(saved.getValue().getPatientId()).isEqualTo(patientIdOf(me));
        assertThat(saved.getValue().getMembers()).singleElement().satisfies(m -> {
            assertThat(m.patientId()).isEqualTo(mumId);
            assertThat(m.relationship()).isEqualTo("Mother");
            assertThat(m.addedBy()).isEqualTo(me);
        });

        mvc.perform(post("/api/patient/family/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"ZZ1990000001P\",\"relationship\":\"Mother\"}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
        verify(familyNetworkService, never()).save(org.mockito.ArgumentMatchers.argThat(
                n -> n.contains("ZZ1990000001P")));
    }

    // ---------------------------------------------------------------------------------

    private Map<String, Object> patient(String username, String email, String firstName, String lastName, String dob,
                                        String gender) {
        Map<String, Object> body = registrationBody(username, email, Role.PATIENT);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("legalFullName", firstName + " " + lastName);
        body.put("dateOfBirth", dob);
        body.put("gender", gender);
        return body;
    }

    private String patientIdOf(UUID userId) {
        return jdbc.queryForObject("select patient_id from patient_profiles where user_id = ?", String.class, userId);
    }
}
