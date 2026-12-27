package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.suvadhari.familyapi.common.util.UuidOrder;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.support.ApiTestSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.test.web.servlet.ResultActions;

/** Building a family through the API, the derived tree, and the validation rules. */
class FamilyNetworkApiIntegrationTest extends ApiTestSupport {

    Patient kasun;
    UUID group;
    UUID me;

    @BeforeEach
    void kasunCreatesHisFamilyNetwork() throws Exception {
        kasun = patient("Kasun", "Perera", Gender.MALE);
        UUID[] created = createGroup(kasun, "Perera family");
        group = created[0];
        me = created[1];
    }

    // ---------------------------------------------------------------------------------------------
    // Groups
    // ---------------------------------------------------------------------------------------------

    @Test
    void creatorBecomesOwnerMember_linkedToTheirExistingAccount() throws Exception {
        getAs(kasun, "/api/family-groups")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].familyName").value("Perera family"))
                .andExpect(jsonPath("$[0].myAccessRole").value("OWNER"))
                .andExpect(jsonPath("$[0].memberCount").value(1));

        getAs(kasun, "/api/family-members/{id}", me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Kasun Perera")) // from the account
                .andExpect(jsonPath("$.isRegisteredUser").value(true))
                .andExpect(jsonPath("$.isCurrentUser").value(true))
                .andExpect(jsonPath("$.accessRole").value("OWNER"));

        Long linked = jdbc.queryForObject("select count(*) from family_members where user_id = ?", Long.class, kasun.userId());
        assertThat(linked).isEqualTo(1);
        assertThat(auditCount(group, "GROUP_CREATED")).isEqualTo(1);
    }

    @Test
    void updateAndArchiveGroup() throws Exception {
        putAs(kasun, Map.of("familyName", "Perera & Silva family"), "/api/family-groups/{id}", group)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familyName").value("Perera & Silva family"));

        postAs(kasun, null, "/api/family-groups/{id}/archive", group)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        // Read-only once archived; nothing was deleted.
        postAs(kasun, Map.of("firstName", "Late addition"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isConflict());
        getAs(kasun, "/api/family-groups/{id}/tree", group).andExpect(status().isOk());
        assertThat(auditCount(group, "GROUP_ARCHIVED")).isEqualTo(1);
    }

    @Test
    void ownedGroupLimitIsEnforced() throws Exception {
        createGroup(kasun, "Second");
        createGroup(kasun, "Third");
        postAs(kasun, Map.of("familyName", "Fourth"), "/api/family-groups").andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------------------------------------
    // Members and relationships, derived through the API
    // ---------------------------------------------------------------------------------------------

    @Test
    void addingParentsAndGrandparents_derivesTheExtendedFamilyInTheTree() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        UUID mother = addRelative(kasun, group, "Anoma", "MOTHER", me, "BIOLOGICAL");
        relate(kasun, group, Map.of("memberAId", father, "memberBId", mother, "relationshipType", "SPOUSE_OF"))
                .andExpect(status().isCreated());
        UUID grandfather = addRelative(kasun, group, "Sunil", "FATHER", father, "BIOLOGICAL");
        UUID grandmother = addRelative(kasun, group, "Seetha", "MOTHER", mother, "BIOLOGICAL");
        UUID uncle = addRelative(kasun, group, "Ruwan", "SON", grandfather, "BIOLOGICAL");
        UUID cousin = addRelative(kasun, group, "Tharindu", "SON", uncle, "BIOLOGICAL");
        UUID sister = addRelative(kasun, group, "Dilini", "DAUGHTER", father, "BIOLOGICAL");
        relate(kasun, group, Map.of("memberAId", mother, "memberBId", sister, "relationshipType", "PARENT_OF",
                "parentageType", "BIOLOGICAL")).andExpect(status().isCreated());

        ResultActions tree = getAs(kasun, "/api/family-groups/{id}/tree", group).andExpect(status().isOk())
                .andExpect(jsonPath("$.rootMemberId").value(me.toString()))
                .andExpect(jsonPath("$.myAccessRole").value("OWNER"));
        Map<String, Map<String, Object>> nodes = nodesByName(tree);

        assertThat(nodes.get("Nimal Perera").get("relationToRoot")).isEqualTo("Father");
        assertThat(nodes.get("Nimal Perera").get("isDerived")).isEqualTo(false);
        assertThat(nodes.get("Anoma Perera").get("relationToRoot")).isEqualTo("Mother");
        assertThat(nodes.get("Sunil Perera").get("relationToRoot")).isEqualTo("Paternal grandfather");
        assertThat(nodes.get("Sunil Perera").get("isDerived")).isEqualTo(true);
        assertThat(nodes.get("Sunil Perera").get("generation")).isEqualTo(-2);
        assertThat(nodes.get("Seetha Perera").get("relationToRoot")).isEqualTo("Maternal grandmother");
        assertThat(nodes.get("Ruwan Perera").get("relationToRoot")).isEqualTo("Paternal uncle");
        assertThat(nodes.get("Tharindu Perera").get("relationToRoot")).isEqualTo("Paternal first cousin");
        assertThat(nodes.get("Dilini Perera").get("relationToRoot")).isEqualTo("Sister");
        assertThat(nodes.get("Kasun Perera").get("isRoot")).isEqualTo(true);

        // Stored edges keep their direction (source = parent); derived ones go root -> relative.
        String body = tree.andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> stored = JsonPath.read(body, "$.relationships[?(@.isDerived == false)]");
        List<Map<String, Object>> derived = JsonPath.read(body, "$.relationships[?(@.isDerived == true)]");
        assertThat(stored).anySatisfy(e -> {
            assertThat(e.get("source")).isEqualTo(father.toString());
            assertThat(e.get("target")).isEqualTo(me.toString());
            assertThat(e.get("type")).isEqualTo("PARENT_OF");
            assertThat(e.get("label")).isEqualTo("Father");
        });
        assertThat(derived).anySatisfy(e -> {
            assertThat(e.get("source")).isEqualTo(me.toString());
            assertThat(e.get("target")).isEqualTo(cousin.toString());
            assertThat(e.get("label")).isEqualTo("Paternal first cousin");
            assertThat(e.get("kinship")).isEqualTo("COUSIN");
        });

        // Only the real connections are stored: 9 stored, none of the derived ones.
        Long storedRows = jdbc.queryForObject("select count(*) from family_relationships where family_group_id = ?",
                Long.class, group);
        assertThat(storedRows).isEqualTo(9);

        // The same network re-centred on the cousin.
        Map<String, Map<String, Object>> fromCousin = nodesByName(
                getAs(kasun, "/api/family-groups/{id}/tree?rootMemberId={root}", group, cousin).andExpect(status().isOk()));
        assertThat(fromCousin.get("Kasun Perera").get("relationToRoot")).isEqualTo("Paternal first cousin");
        assertThat(fromCousin.get("Nimal Perera").get("relationToRoot")).isEqualTo("Paternal uncle");
        assertThat(fromCousin.get("Sunil Perera").get("relationToRoot")).isEqualTo("Paternal grandfather");
        assertThat(grandmother).isNotNull();
    }

    @Test
    void relativesEndpoint_andHereditaryFilterExcludesAdoptiveAndMarriageTies() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        addRelative(kasun, group, "Nadeesha", "WIFE", me, null);
        addRelative(kasun, group, "Amaya", "DAUGHTER", me, "ADOPTIVE");
        addRelative(kasun, group, "Sahan", "SON", me, "BIOLOGICAL");

        getAs(kasun, "/api/family-members/{id}/relatives", me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[?(@.displayName == 'Amaya Perera')].label").value(hasItem("Adopted daughter")))
                .andExpect(jsonPath("$[?(@.displayName == 'Amaya Perera')].lineage").value(hasItem("ADOPTIVE")))
                .andExpect(jsonPath("$[?(@.displayName == 'Nadeesha Perera')].label").value(hasItem("Wife")));

        getAs(kasun, "/api/family-members/{id}/relatives?hereditaryOnly=true", me)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].displayName").value(org.hamcrest.Matchers.containsInAnyOrder("Nimal Perera", "Sahan Perera")))
                .andExpect(jsonPath("$[*].isHereditary").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(true))));

        // From the father's side the adopted granddaughter is labelled as such.
        getAs(kasun, "/api/family-members/{id}/relationships", father)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct[0].label").value("Son"))
                .andExpect(jsonPath("$.derived[?(@.displayName == 'Amaya Perera')].label").value(hasItem("Adoptive granddaughter")));
    }

    @Test
    void siblingWithSameParents_isDerived_otherwiseStoredAsASiblingLink() throws Exception {
        addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        addRelative(kasun, group, "Anoma", "MOTHER", me, "BIOLOGICAL");

        Map<String, Object> brother = new HashMap<>(Map.of("firstName", "Chathura", "relation", "BROTHER",
                "relativeOfMemberId", me, "shareParents", true));
        ResultActions added = postAs(kasun, brother, "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.relationships", hasSize(2)))
                .andExpect(jsonPath("$.relationships[*].relationshipType").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("PARENT_OF"))))
                .andExpect(jsonPath("$.member.gender").value("MALE")); // implied by "brother"
        UUID chathura = UUID.fromString(read(added, "$.member.id"));

        Map<String, Map<String, Object>> nodes = nodesByName(getAs(kasun, "/api/family-groups/{id}/tree", group));
        assertThat(nodes.get("Chathura").get("relationToRoot")).isEqualTo("Brother");
        assertThat(nodes.get("Chathura").get("isDerived")).isEqualTo(true);
        assertThat(nodes.get("Chathura").get("isHereditary")).isEqualTo(true);

        // A sister whose parents are not recorded: a sibling link, as said, not a guessed parentage.
        postAs(kasun, Map.of("firstName", "Iresha", "relation", "SISTER", "relativeOfMemberId", chathura),
                "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.relationships[0].relationshipType").value("SIBLING_OF"))
                .andExpect(jsonPath("$.relationships[0].parentageType").doesNotExist());
        Map<String, Map<String, Object>> after = nodesByName(getAs(kasun, "/api/family-groups/{id}/tree", group));
        assertThat(after.get("Iresha").get("relationToRoot")).isNull(); // Chathura's sister, not provably Kasun's
    }

    @Test
    void spousesIncludingAFormerMarriage() throws Exception {
        UUID first = addPerson(kasun, group, "Priya", "FEMALE");
        relate(kasun, group, Map.of("memberAId", me, "memberBId", first, "relationshipType", "SPOUSE_OF",
                "unionStatus", "DIVORCED", "effectiveFrom", "2010-02-14", "effectiveTo", "2015-06-01"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value("Former spouses"));
        addRelative(kasun, group, "Nadeesha", "WIFE", me, null);

        getAs(kasun, "/api/family-members/{id}/relatives", me)
                .andExpect(jsonPath("$[?(@.displayName == 'Priya')].label").value(hasItem("Former wife")))
                .andExpect(jsonPath("$[?(@.displayName == 'Nadeesha Perera')].label").value(hasItem("Wife")));
    }

    @Test
    void childWithBothParents_viaCoParent() throws Exception {
        UUID wife = addRelative(kasun, group, "Nadeesha", "WIFE", me, null);
        Map<String, Object> son = new HashMap<>(Map.of("firstName", "Sahan", "relation", "SON",
                "relativeOfMemberId", me, "coParentMemberId", wife, "parentageType", "BIOLOGICAL"));
        postAs(kasun, son, "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.relationships", hasSize(2)))
                .andExpect(jsonPath("$.relationships[*].label").value(org.hamcrest.Matchers.containsInAnyOrder("Father", "Mother")));
    }

    @Test
    void addingIsAtomic_aRejectedRelationshipLeavesNoMemberBehind() throws Exception {
        long before = memberCount();
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        addRelative(kasun, group, "Anoma", "MOTHER", me, "BIOLOGICAL");
        // A third biological parent is rejected, and so is the member created in the same request.
        postAs(kasun, Map.of("firstName", "Extra", "relation", "FATHER", "relativeOfMemberId", me,
                "parentageType", "BIOLOGICAL"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Kasun already has two biological parents recorded"));
        assertThat(memberCount()).isEqualTo(before + 2);
        assertThat(father).isNotNull();
    }

    // ---------------------------------------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------------------------------------

    @Test
    void aPersonCannotBeConnectedToThemselves() throws Exception {
        relate(kasun, group, Map.of("memberAId", me, "memberBId", me, "relationshipType", "SPOUSE_OF"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A person cannot be related to themselves"));
    }

    @Test
    void duplicateRelationshipsAreRejected_inEitherOrderForSymmetricOnes() throws Exception {
        UUID wife = addRelative(kasun, group, "Nadeesha", "WIFE", me, null);
        relate(kasun, group, Map.of("memberAId", wife, "memberBId", me, "relationshipType", "SPOUSE_OF"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This relationship is already recorded"));

        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        relate(kasun, group, Map.of("memberAId", father, "memberBId", me, "relation", "FATHER", "parentageType", "ADOPTIVE"))
                .andExpect(status().isConflict());
    }

    @Test
    void circularParentChildConnectionsAreRejected() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        UUID grandfather = addRelative(kasun, group, "Sunil", "FATHER", father, "BIOLOGICAL");
        UUID son = addRelative(kasun, group, "Sahan", "SON", me, "BIOLOGICAL");

        // Reverse of an existing link.
        relate(kasun, group, Map.of("memberAId", me, "memberBId", father, "relationshipType", "PARENT_OF",
                "parentageType", "BIOLOGICAL"))
                .andExpect(status().isBadRequest());
        // A grandchild cannot become the ancestor of his own great-grandfather (3 generations up the CTE).
        relate(kasun, group, Map.of("memberAId", son, "memberBId", grandfather, "relationshipType", "PARENT_OF",
                "parentageType", "ADOPTIVE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Sunil is already an ancestor of Sahan, so Sahan cannot be their parent"));
        // Nor be married to them.
        relate(kasun, group, Map.of("memberAId", son, "memberBId", grandfather, "relationshipType", "SPOUSE_OF"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void relationshipAttributesAreValidated() throws Exception {
        UUID other = addPerson(kasun, group, "Ruwan", "MALE");
        // Parentage is required, never assumed.
        relate(kasun, group, Map.of("memberAId", other, "memberBId", me, "relationshipType", "PARENT_OF"))
                .andExpect(status().isBadRequest());
        postAs(kasun, Map.of("firstName", "Nimal", "relation", "FATHER", "relativeOfMemberId", me),
                "/api/family-groups/{id}/members", group)
                .andExpect(status().isBadRequest());
        // A "father" must not be recorded as female.
        postAs(kasun, Map.of("firstName", "Anoma", "gender", "FEMALE", "relation", "FATHER", "relativeOfMemberId", me,
                "parentageType", "BIOLOGICAL"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isBadRequest());
        // Marriage status only on marriages; type xor relation.
        relate(kasun, group, Map.of("memberAId", other, "memberBId", me, "relationshipType", "SIBLING_OF",
                "unionStatus", "CURRENT"))
                .andExpect(status().isBadRequest());
        relate(kasun, group, Map.of("memberAId", other, "memberBId", me, "relationshipType", "SIBLING_OF",
                "relation", "BROTHER"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aParentMustBeBornBeforeTheirChild_whenBothDatesAreKnown() throws Exception {
        UUID older = postMember(Map.of("firstName", "Young", "dateOfBirth", "2010-01-01"));
        UUID child = postMember(Map.of("firstName", "Old", "dateOfBirth", "1950-01-01"));
        relate(kasun, group, Map.of("memberAId", older, "memberBId", child, "relationshipType", "PARENT_OF",
                "parentageType", "BIOLOGICAL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Young must be born before Old to be their parent"));
    }

    @Test
    void bothMembersMustBelongToTheSameNetwork() throws Exception {
        UUID[] otherGroup = createGroup(kasun, "Wife's family");
        UUID stranger = addPerson(kasun, otherGroup[0], "Gamini", "MALE");
        relate(kasun, group, Map.of("memberAId", stranger, "memberBId", me, "relationshipType", "PARENT_OF",
                "parentageType", "BIOLOGICAL"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Both people must be current members of this family network"));
    }

    // ---------------------------------------------------------------------------------------------
    // Removal
    // ---------------------------------------------------------------------------------------------

    @Test
    void removingARelationshipKeepsBothMembers() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        String relationshipId = read(getAs(kasun, "/api/family-groups/{id}/relationships", group), "$[0].id");

        deleteAs(kasun, "/api/family-relationships/{id}", relationshipId).andExpect(status().isOk());

        getAs(kasun, "/api/family-groups/{id}/relationships", group).andExpect(jsonPath("$", hasSize(0)));
        getAs(kasun, "/api/family-members/{id}", father).andExpect(status().isOk());
        getAs(kasun, "/api/family-members/{id}", me).andExpect(status().isOk())
                .andExpect(jsonPath("$.isRegisteredUser").value(true));
        // Kept for the audit trail, marked removed.
        assertThat(jdbc.queryForObject("select status from family_relationships where id = ?::uuid", String.class,
                relationshipId)).isEqualTo("REMOVED");
        assertThat(auditCount(group, "RELATIONSHIP_REMOVED")).isEqualTo(1);
        deleteAs(kasun, "/api/family-relationships/{id}", relationshipId).andExpect(status().isNotFound());
    }

    @Test
    void removingAMemberRemovesTheirConnections_butTheOwnerCannotBeRemoved() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        addRelative(kasun, group, "Sunil", "FATHER", father, "BIOLOGICAL");

        deleteAs(kasun, "/api/family-members/{id}", father).andExpect(status().isOk());
        getAs(kasun, "/api/family-groups/{id}/relationships", group).andExpect(jsonPath("$", hasSize(0)));
        getAs(kasun, "/api/family-members/{id}", father).andExpect(status().isNotFound());

        deleteAs(kasun, "/api/family-members/{id}", me).andExpect(status().isBadRequest());
        assertThat(auditCount(group, "MEMBER_REMOVED")).isEqualTo(1);
        assertThat(auditCount(group, "RELATIONSHIP_REMOVED")).isEqualTo(2);
    }

    @Test
    void editingAnUnlinkedRelative_butNotALinkedAccountsProfile() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        putAs(kasun, Map.of("firstName", "Nimal Kumara", "dateOfBirth", "1960-03-04"), "/api/family-members/{id}", father)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Nimal Kumara"))
                .andExpect(jsonPath("$.dateOfBirth").value("1960-03-04"))
                .andExpect(jsonPath("$.birthYear").value(1960));

        putAs(kasun, Map.of("firstName", "Someone else"), "/api/family-members/{id}", me)
                .andExpect(status().isBadRequest());
        assertThat(auditCount(group, "MEMBER_UPDATED")).isEqualTo(1);
    }

    // ---------------------------------------------------------------------------------------------
    // Database constraints back the service rules
    // ---------------------------------------------------------------------------------------------

    @Test
    void databaseRejectsInvalidRowsEvenIfTheServiceWereBypassed() throws Exception {
        UUID father = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        UUID first = UuidOrder.isBefore(father, me) ? father : me;
        UUID second = first.equals(father) ? me : father;
        String insert = "insert into family_relationships (id, family_group_id, member_a_id, member_b_id, "
                + "relationship_type, parentage_type, union_status, created_by) values (?, ?, ?, ?, ?, ?, ?, ?)";

        // duplicate live parent link
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, father, me, "PARENT_OF", "BIOLOGICAL",
                null, kasun.userId())).isInstanceOf(DataAccessException.class);
        // symmetric link stored in the non-canonical order
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, second, first, "SPOUSE_OF", null,
                "CURRENT", kasun.userId())).isInstanceOf(DataAccessException.class);
        // self link
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, me, me, "SIBLING_OF", null, null,
                kasun.userId())).isInstanceOf(DataAccessException.class);
        // parent link without parentage; marriage without a status
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, me, father, "PARENT_OF", null, null,
                kasun.userId())).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, first, second, "SPOUSE_OF", null, null,
                kasun.userId())).isInstanceOf(DataAccessException.class);
        // member of another network
        UUID otherGroup = createGroup(kasun, "Other")[0];
        UUID outsider = addPerson(kasun, otherGroup, "Outsider", null);
        assertThatThrownBy(() -> jdbc.update(insert, UUID.randomUUID(), group, outsider, me, "PARENT_OF", "BIOLOGICAL",
                null, kasun.userId())).isInstanceOf(DataAccessException.class);
        // the audit trail is append-only
        assertThatThrownBy(() -> jdbc.update("delete from family_audit_events")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("update family_audit_events set action = 'X'"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void javaUuidOrderMatchesPostgres() {
        for (int i = 0; i < 200; i++) {
            UUID a = UUID.randomUUID();
            UUID b = UUID.randomUUID();
            Boolean pgLess = jdbc.queryForObject("select ?::uuid < ?::uuid", Boolean.class, a.toString(), b.toString());
            assertThat(UuidOrder.isBefore(a, b)).as("%s < %s", a, b).isEqualTo(pgLess);
        }
    }

    // ---------------------------------------------------------------------------------------------

    private UUID postMember(Map<String, Object> body) throws Exception {
        return UUID.fromString(read(postAs(kasun, body, "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated()), "$.member.id"));
    }

    private long memberCount() {
        Long count = jdbc.queryForObject("select count(*) from family_members where family_group_id = ?", Long.class, group);
        return count == null ? 0 : count;
    }

    private static Map<String, Map<String, Object>> nodesByName(ResultActions tree) throws Exception {
        List<Map<String, Object>> nodes = JsonPath.read(tree.andReturn().getResponse().getContentAsString(), "$.members");
        Map<String, Map<String, Object>> byName = new HashMap<>();
        nodes.forEach(n -> byName.put((String) n.get("name"), n));
        return byName;
    }
}
