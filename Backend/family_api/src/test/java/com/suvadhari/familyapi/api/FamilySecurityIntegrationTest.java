package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.support.ApiTestSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/** Authentication, per-network authorization, and what family membership does (not) expose. */
class FamilySecurityIntegrationTest extends ApiTestSupport {

    Patient kasun;
    Patient stranger;
    UUID group;
    UUID me;
    UUID father;

    @BeforeEach
    void network() throws Exception {
        kasun = patient("Kasun", "Perera", Gender.MALE);
        stranger = patient("Saman", "Silva", Gender.MALE);
        UUID[] created = createGroup(kasun, "Perera family");
        group = created[0];
        me = created[1];
        father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
    }

    @Test
    void requestsWithoutAValidAccessTokenAreRejected() throws Exception {
        mvc.perform(get("/api/family-groups")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/family-groups").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""));
    }

    @Test
    void onlyPatientsUseTheFamilyApi() throws Exception {
        String doctor = token(UUID.randomUUID(), "dr.silva", "DOCTOR");
        mvc.perform(get("/api/family-groups/{id}/tree", group).header(HttpHeaders.AUTHORIZATION, "Bearer " + doctor))
                .andExpect(status().isForbidden());
        String admin = token(UUID.randomUUID(), "admin", "ADMIN");
        mvc.perform(get("/api/family-groups").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(status().isForbidden());
    }

    @Test
    void anotherPatientCannotSeeOrChangeTheNetwork_anditsExistenceIsNotRevealed() throws Exception {
        getAs(stranger, "/api/family-groups").andExpect(jsonPath("$", hasSize(0)));
        getAs(stranger, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-groups/{id}/tree", group).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-groups/{id}/members", group).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-groups/{id}/relationships", group).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-members/{id}", father).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-members/{id}/relatives", me).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-members/{id}/relationships", me).andExpect(status().isNotFound());

        postAs(stranger, Map.of("firstName", "Intruder"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isNotFound());
        relateAsStranger(Map.of("memberAId", father, "memberBId", me, "relationshipType", "SIBLING_OF"))
                .andExpect(status().isNotFound());
        putAs(stranger, Map.of("firstName", "Changed"), "/api/family-members/{id}", father).andExpect(status().isNotFound());
        deleteAs(stranger, "/api/family-members/{id}", father).andExpect(status().isNotFound());
        deleteAs(stranger, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
        postAs(stranger, null, "/api/family-groups/{id}/archive", group).andExpect(status().isNotFound());
        String relationshipId = read(getAs(kasun, "/api/family-groups/{id}/relationships", group), "$[0].id");
        deleteAs(stranger, "/api/family-relationships/{id}", relationshipId).andExpect(status().isNotFound());
        postAs(stranger, Map.of("familyMemberId", father, "patientId", stranger.patientId()), "/api/family-invitations")
                .andExpect(status().isNotFound());

        // Nothing changed.
        getAs(kasun, "/api/family-groups/{id}/members", group).andExpect(jsonPath("$", hasSize(2)));
        getAs(kasun, "/api/family-groups/{id}/relationships", group).andExpect(jsonPath("$", hasSize(1)));
    }

    private org.springframework.test.web.servlet.ResultActions relateAsStranger(Map<String, Object> body) throws Exception {
        return postAs(stranger, body, "/api/family-groups/{id}/relationships", group);
    }

    @Test
    void familyMembershipExposesRelationshipInformationOnly_neverMedicalRecords() throws Exception {
        Patient nimal = patient("Nimal", "Perera", Gender.MALE);
        String invitation = read(postAs(kasun, Map.of("familyMemberId", father, "patientId", nimal.patientId()),
                "/api/family-invitations"), "$.id");
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());

        Set<String> allowedMemberFields = Set.of("id", "familyGroupId", "displayName", "firstName", "lastName", "gender",
                "birthYear", "dateOfBirth", "isRegisteredUser", "isCurrentUser", "accessRole", "pendingInvitation",
                "createdAt");
        Set<String> allowedNodeFields = Set.of("id", "name", "firstName", "lastName", "gender", "birthYear",
                "isRegisteredUser", "isRoot", "isCurrentUser", "hasPendingInvitation", "generation", "relationToRoot",
                "kinship", "lineage", "side", "isDerived", "isHereditary");

        for (Patient viewer : List.of(kasun, nimal)) {
            String members = getAs(viewer, "/api/family-groups/{id}/members", group).andReturn().getResponse().getContentAsString();
            List<Map<String, Object>> memberList = JsonPath.read(members, "$");
            memberList.forEach(m -> assertThat(allowedMemberFields).containsAll(m.keySet()));

            String tree = getAs(viewer, "/api/family-groups/{id}/tree", group).andReturn().getResponse().getContentAsString();
            List<Map<String, Object>> nodes = JsonPath.read(tree, "$.members");
            nodes.forEach(n -> assertThat(allowedNodeFields).containsAll(n.keySet()));
            assertThat(tree.toLowerCase()).doesNotContain("allerg", "condition", "diagnos", "observation", "blood",
                    "medication", "nationalid", "email", "phone", "address");
        }
        // A linked account's own identifiers and birth date are not shared with the family.
        getAs(kasun, "/api/family-members/{id}", father)
                .andExpect(jsonPath("$.dateOfBirth").doesNotExist())
                .andExpect(jsonPath("$.patientId").doesNotExist());
        // No clinical endpoints exist in this service.
        getAs(nimal, "/api/family-members/{id}/medical-records", me).andExpect(status().isNotFound());
        getAs(nimal, "/api/family-members/{id}/history", me).andExpect(status().isNotFound());
    }

    @Test
    void viewersDoNotSeeEditorOnlyDetails() throws Exception {
        postAs(kasun, Map.of("firstName", "Sunil", "dateOfBirth", "1935-05-05"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated());
        Patient nimal = patient("Nimal", "Perera", Gender.MALE);
        String invitation = read(postAs(kasun, Map.of("familyMemberId", father, "patientId", nimal.patientId()),
                "/api/family-invitations"), "$.id");
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());

        getAs(kasun, "/api/family-groups/{id}/members", group)
                .andExpect(jsonPath("$[?(@.firstName == 'Sunil')].dateOfBirth").value(org.hamcrest.Matchers.hasItem("1935-05-05")));
        getAs(nimal, "/api/family-groups/{id}/members", group)
                .andExpect(jsonPath("$[?(@.firstName == 'Sunil')].birthYear").value(org.hamcrest.Matchers.hasItem(1935)))
                .andExpect(jsonPath("$[?(@.firstName == 'Sunil')].dateOfBirth").isEmpty());
    }

    // ---------------------------------------------------------------------------------------------
    // Internal (service-to-service) endpoint
    // ---------------------------------------------------------------------------------------------

    @Test
    void internalEndpointNeedsTheServiceKey_userTokensAreNotEnough() throws Exception {
        String path = "/internal/family/users/{userId}/biological-relatives";
        mvc.perform(get(path, kasun.userId())).andExpect(status().isUnauthorized());
        mvc.perform(get(path, kasun.userId()).header("X-Internal-Api-Key", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(get(path, kasun.userId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + kasun.token()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(path, kasun.userId()).header("X-Internal-Api-Key", internalApiKey)).andExpect(status().isOk());
        // and the key does not open the patient API
        mvc.perform(get("/api/family-groups").header("X-Internal-Api-Key", internalApiKey))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void hereditaryLookupReturnsOnlyRegisteredBiologicalRelatives() throws Exception {
        Patient nimal = patient("Nimal", "Perera", Gender.MALE);
        Patient amaya = patient("Amaya", "Perera", Gender.FEMALE);
        Patient nadeesha = patient("Nadeesha", "Perera", Gender.FEMALE);
        UUID wifeSlot = addRelative(kasun, group, "Nadeesha", "WIFE", me, null);
        UUID adoptedSlot = addRelative(kasun, group, "Amaya", "DAUGHTER", me, "ADOPTIVE");
        addRelative(kasun, group, "Sunil", "FATHER", father, "BIOLOGICAL"); // biological but has no account
        for (Object[] link : List.of(new Object[] {father, nimal}, new Object[] {wifeSlot, nadeesha},
                new Object[] {adoptedSlot, amaya})) {
            Patient invitee = (Patient) link[1];
            String invitation = read(postAs(kasun, Map.of("familyMemberId", link[0], "patientId", invitee.patientId()),
                    "/api/family-invitations"), "$.id");
            postAs(invitee, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());
        }

        mvc.perform(get("/internal/family/users/{userId}/biological-relatives", kasun.userId())
                        .header("X-Internal-Api-Key", internalApiKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(kasun.userId().toString()))
                .andExpect(jsonPath("$.relatives", hasSize(1)))
                .andExpect(jsonPath("$.relatives[0].userId").value(nimal.userId().toString()))
                .andExpect(jsonPath("$.relatives[0].kinship").value("PARENT"))
                .andExpect(jsonPath("$.relatives[0].degree").value(1));

        mvc.perform(get("/internal/family/users/{userId}/biological-relatives?maxDegree=9", kasun.userId())
                        .header("X-Internal-Api-Key", internalApiKey))
                .andExpect(status().isBadRequest());
    }
}
