package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.support.ApiTestSupport;
import com.suvadhari.familyapi.support.RecordingNotificationSender.Delivery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The owner deletes a network; managers and viewers can only leave it. */
class FamilyGroupDeletionIntegrationTest extends ApiTestSupport {

    Patient kasun;
    Patient nimal;
    Patient saman;
    UUID group;
    UUID me;
    UUID fatherSlot;
    UUID uncleSlot;

    @BeforeEach
    void networkWithAManagerAndAPendingInvitation() throws Exception {
        kasun = patient("Kasun", "Perera", Gender.MALE);
        nimal = patient("Nimal", "Perera", Gender.MALE);
        saman = patient("Saman", "Perera", Gender.MALE);
        UUID[] created = createGroup(kasun, "Perera family");
        group = created[0];
        me = created[1];
        fatherSlot = addRelative(kasun, group, "Nimal", "FATHER", me, "BIOLOGICAL");
        String invitation = read(postAs(kasun, Map.of("familyMemberId", fatherSlot, "patientId", nimal.patientId()),
                "/api/family-invitations"), "$.id");
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());
        putAs(kasun, Map.of("accessRole", "MANAGER"), "/api/family-members/{id}", fatherSlot).andExpect(status().isOk());
        uncleSlot = addPerson(kasun, group, "Saman", "MALE");
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", saman.patientId()), "/api/family-invitations")
                .andExpect(status().isCreated());
    }

    @Test
    void theOwnerDeletesTheNetwork_itIsGoneForEveryone_andLinkedMembersAreTold() throws Exception {
        int before = deliverNotifications().size();

        deleteAs(kasun, "/api/family-groups/{id}", group)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Family network deleted"));

        for (Patient p : List.of(kasun, nimal)) {
            getAs(p, "/api/family-groups").andExpect(jsonPath("$", hasSize(0)));
            getAs(p, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
            getAs(p, "/api/family-groups/{id}/tree", group).andExpect(status().isNotFound());
            getAs(p, "/api/family-members/{id}", me).andExpect(status().isNotFound());
        }
        // The pending invitation was withdrawn: Saman can no longer see or accept it.
        getAs(saman, "/api/family-invitations/my-invitations").andExpect(jsonPath("$", hasSize(0)));
        // Kept for the audit history: the rows are marked, not removed.
        Map<String, Object> row = jdbc.queryForMap("select status, deleted_at is not null as deleted from family_groups where id = ?", group);
        assertThat(row).containsEntry("status", "DELETED").containsEntry("deleted", true);
        assertThat(jdbc.queryForObject("select count(*) from family_members where family_group_id = ?", Long.class, group))
                .isEqualTo(3);
        assertThat(auditCount(group, "GROUP_DELETED")).isEqualTo(1);

        List<Delivery> sent = deliverNotifications().subList(before, deliverNotifications().size());
        List<Delivery> notices = sent.stream().filter(d -> "NOTIFY".equals(d.kind())).toList();
        assertThat(notices).singleElement().satisfies(n -> {
            assertThat(n.get("recipientUserId")).isEqualTo(nimal.userId().toString()); // not the owner, not Saman (never linked)
            assertThat(n.get("type")).isEqualTo("FAMILY_NETWORK_DELETED");
            assertThat(n.get("body")).isEqualTo("Kasun Perera deleted the family network “Perera family”. "
                    + "Your CHMS account and medical records are not affected.");
        });
        // ...and Saman's invitation notification is closed.
        assertThat(sent).anySatisfy(d -> assertThat(d.kind()).isEqualTo("RESOLVE"));

        // A deleted network no longer counts towards the owner's limit, and cannot be deleted twice.
        deleteAs(kasun, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
    }

    @Test
    void anArchivedNetworkCanStillBeDeleted() throws Exception {
        postAs(kasun, null, "/api/family-groups/{id}/archive", group).andExpect(status().isOk());
        deleteAs(kasun, "/api/family-groups/{id}", group).andExpect(status().isOk());
        getAs(kasun, "/api/family-groups").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void aManagerCannotDeleteOrArchive_butCanLeave() throws Exception {
        deleteAs(nimal, "/api/family-groups/{id}", group).andExpect(status().isForbidden());
        postAs(nimal, null, "/api/family-groups/{id}/archive", group).andExpect(status().isForbidden());

        deleteAs(nimal, "/api/family-members/{id}", fatherSlot)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("You have left the family network"));

        getAs(nimal, "/api/family-groups").andExpect(jsonPath("$", hasSize(0)));
        // Only Nimal's own view changed: the network and the person in the tree stay for everyone else.
        getAs(kasun, "/api/family-groups/{id}/members", group).andExpect(jsonPath("$", hasSize(3)));
        getAs(kasun, "/api/family-members/{id}", fatherSlot).andExpect(jsonPath("$.isRegisteredUser").value(false));
    }
}
