package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.support.ApiTestSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Consent-based linking of existing CHMS accounts. */
class FamilyInvitationIntegrationTest extends ApiTestSupport {

    Patient kasun;
    Patient nimal;
    UUID group;
    UUID me;
    UUID fatherSlot;

    @BeforeEach
    void kasunAddsHisFatherByName() throws Exception {
        kasun = patient("Kasun", "Perera", Gender.MALE);
        nimal = patient("Nimal", "Perera", Gender.MALE); // already registered in the CHMS
        UUID[] created = createGroup(kasun, "Perera family");
        group = created[0];
        me = created[1];
        fatherSlot = addRelative(kasun, group, "Thaththa", "FATHER", me, "BIOLOGICAL");
    }

    private UUID invite(UUID memberId, String patientId) throws Exception {
        return UUID.fromString(read(postAs(kasun, Map.of("familyMemberId", memberId, "patientId", patientId),
                "/api/family-invitations").andExpect(status().isCreated()), "$.id"));
    }

    @Test
    void addingARelativeNeverLinksAnAccountByItself_evenWithAMatchingName() throws Exception {
        UUID namesake = addPerson(kasun, group, "Nimal", "MALE");
        jdbc.update("update family_members set last_name = 'Perera' where id = ?", namesake);
        getAs(kasun, "/api/family-members/{id}", namesake)
                .andExpect(jsonPath("$.isRegisteredUser").value(false))
                .andExpect(jsonPath("$.accessRole").doesNotExist());
        // Nimal cannot see the network until he accepts an invitation.
        getAs(nimal, "/api/family-groups").andExpect(jsonPath("$", hasSize(0)));
        getAs(nimal, "/api/family-groups/{id}/tree", group).andExpect(status().isNotFound());
    }

    @Test
    void inviteeSeesWhoInvitedThemAndAsWhom_thenAcceptingLinksTheirExistingAccount() throws Exception {
        UUID invitation = invite(fatherSlot, nimal.patientId().toLowerCase()); // patient IDs are case-insensitive

        getAs(kasun, "/api/family-members/{id}", fatherSlot)
                .andExpect(jsonPath("$.pendingInvitation.id").value(invitation.toString()));

        getAs(nimal, "/api/family-invitations/my-invitations")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].familyName").value("Perera family"))
                .andExpect(jsonPath("$[0].invitedByName").value("Kasun Perera"))
                .andExpect(jsonPath("$[0].memberName").value("Thaththa Perera"))
                .andExpect(jsonPath("$[0].relationToInviter").value("Father"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(group.toString()))
                .andExpect(jsonPath("$.myMemberId").value(fatherSlot.toString()))
                .andExpect(jsonPath("$.myAccessRole").value("VIEWER"));

        // Linked to the existing account: no new account or patient record, profile from the account.
        getAs(kasun, "/api/family-members/{id}", fatherSlot)
                .andExpect(jsonPath("$.isRegisteredUser").value(true))
                .andExpect(jsonPath("$.displayName").value("Nimal Perera"))
                .andExpect(jsonPath("$.accessRole").value("VIEWER"))
                .andExpect(jsonPath("$.pendingInvitation").doesNotExist());
        assertThat(jdbc.queryForObject("select user_id from family_members where id = ?", UUID.class, fatherSlot))
                .isEqualTo(nimal.userId());

        // Nimal now sees the network, centred on himself, with Kasun as his son.
        getAs(nimal, "/api/family-groups").andExpect(jsonPath("$[0].myAccessRole").value("VIEWER"));
        getAs(nimal, "/api/family-groups/{id}/tree", group)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rootMemberId").value(fatherSlot.toString()))
                .andExpect(jsonPath("$.members[?(@.id == '" + me + "')].relationToRoot").value("Son"));
        getAs(nimal, "/api/family-invitations/my-invitations").andExpect(jsonPath("$", hasSize(0)));

        assertThat(auditCount(group, "INVITATION_SENT")).isEqualTo(1);
        assertThat(auditCount(group, "INVITATION_ACCEPTED")).isEqualTo(1);
        assertThat(auditCount(group, "MEMBER_LINKED")).isEqualTo(1);
    }

    @Test
    void aViewerCanReadButNotChangeTheNetwork_untilTheOwnerMakesThemAManager() throws Exception {
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invite(fatherSlot, nimal.patientId()))
                .andExpect(status().isOk());

        postAs(nimal, Map.of("firstName", "Ruwan"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isForbidden());
        putAs(nimal, Map.of("familyName", "Mine now"), "/api/family-groups/{id}", group).andExpect(status().isForbidden());
        deleteAs(nimal, "/api/family-groups/{id}", group).andExpect(status().isForbidden());

        putAs(kasun, Map.of("accessRole", "MANAGER"), "/api/family-members/{id}", fatherSlot)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessRole").value("MANAGER"));
        postAs(nimal, Map.of("firstName", "Ruwan"), "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated());
        // ...but a manager cannot hand out access or remove the owner.
        putAs(nimal, Map.of("accessRole", "VIEWER"), "/api/family-members/{id}", fatherSlot).andExpect(status().isForbidden());
        deleteAs(nimal, "/api/family-members/{id}", me).andExpect(status().isBadRequest());
        assertThat(auditCount(group, "MEMBER_ACCESS_CHANGED")).isEqualTo(1);
    }

    @Test
    void rejectingLeavesTheMemberUnlinked_andANewInvitationCanBeSent() throws Exception {
        UUID invitation = invite(fatherSlot, nimal.patientId());
        postAs(nimal, null, "/api/family-invitations/{id}/reject", invitation).andExpect(status().isOk());

        getAs(kasun, "/api/family-members/{id}", fatherSlot).andExpect(jsonPath("$.isRegisteredUser").value(false));
        getAs(nimal, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isConflict());
        assertThat(auditCount(group, "INVITATION_REJECTED")).isEqualTo(1);

        invite(fatherSlot, nimal.patientId());
    }

    @Test
    void onlyTheInviteeCanAnswer() throws Exception {
        Patient stranger = patient("Saman", "Silva", Gender.MALE);
        UUID invitation = invite(fatherSlot, nimal.patientId());
        postAs(stranger, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isNotFound());
        postAs(kasun, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isNotFound());
        postAs(stranger, null, "/api/family-invitations/{id}/reject", invitation).andExpect(status().isNotFound());
        getAs(stranger, "/api/family-invitations/my-invitations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void invitationRules() throws Exception {
        invite(fatherSlot, nimal.patientId());
        // one open invitation per member, and per invitee in a network
        postAs(kasun, Map.of("familyMemberId", fatherSlot, "patientId", nimal.patientId()), "/api/family-invitations")
                .andExpect(status().isConflict());
        UUID uncleSlot = addPerson(kasun, group, "Ruwan", "MALE");
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", nimal.patientId()), "/api/family-invitations")
                .andExpect(status().isConflict());
        // cannot invite someone already in the network (here: the owner himself)
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", kasun.patientId()), "/api/family-invitations")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This patient is already a member of this family network"));
        // unknown patient ID, malformed patient ID
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", "ZZ1990999999P"), "/api/family-invitations")
                .andExpect(status().isNotFound());
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", "not-an-id"), "/api/family-invitations")
                .andExpect(status().isBadRequest());
        // directory down: a clear error, never a guess
        directory.setDown(true);
        postAs(kasun, Map.of("familyMemberId", uncleSlot, "patientId", "ZZ1990999999P"), "/api/family-invitations")
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void aMemberAlreadyLinkedCannotBeInvitedAgain_andAUserCannotBeLinkedTwiceInOneNetwork() throws Exception {
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invite(fatherSlot, nimal.patientId()))
                .andExpect(status().isOk());
        Patient saman = patient("Saman", "Silva", Gender.MALE);
        postAs(kasun, Map.of("familyMemberId", fatherSlot, "patientId", saman.patientId()), "/api/family-invitations")
                .andExpect(status().isConflict());
        UUID otherSlot = addPerson(kasun, group, "Someone", null);
        postAs(kasun, Map.of("familyMemberId", otherSlot, "patientId", nimal.patientId()), "/api/family-invitations")
                .andExpect(status().isConflict());
    }

    @Test
    void expiredInvitationsCannotBeAccepted() throws Exception {
        UUID invitation = invite(fatherSlot, nimal.patientId());
        jdbc.update("update family_invitations set expires_at = now() - interval '1 minute' where id = ?", invitation);

        getAs(nimal, "/api/family-invitations/my-invitations").andExpect(jsonPath("$", hasSize(0)));
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isConflict());
    }

    @Test
    void withdrawnInvitation_andRemovingTheMemberCancelsItsInvitation() throws Exception {
        UUID invitation = invite(fatherSlot, nimal.patientId());
        postAs(kasun, null, "/api/family-invitations/{id}/cancel", invitation).andExpect(status().isOk());
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isConflict());

        UUID second = invite(fatherSlot, nimal.patientId());
        deleteAs(kasun, "/api/family-members/{id}", fatherSlot).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select invitation_status from family_invitations where id = ?", String.class, second))
                .isEqualTo("CANCELLED");
    }

    @Test
    void invitingWhileAddingTheRelative() throws Exception {
        postAs(kasun, Map.of("firstName", "Amma", "relation", "MOTHER", "relativeOfMemberId", me,
                        "parentageType", "BIOLOGICAL", "invitePatientId", nimal.patientId()),
                "/api/family-groups/{id}/members", group)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invitation.id").exists())
                .andExpect(jsonPath("$.member.isRegisteredUser").value(false));
        getAs(nimal, "/api/family-invitations/my-invitations")
                .andExpect(jsonPath("$[0].relationToInviter").value("Mother"));
    }

    @Test
    void aLinkedMemberMayLeave_theirAccountIsUnlinkedAndThePersonStaysInTheTree() throws Exception {
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invite(fatherSlot, nimal.patientId()))
                .andExpect(status().isOk());

        deleteAs(nimal, "/api/family-members/{id}", fatherSlot)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("You have left the family network"));

        getAs(nimal, "/api/family-groups/{id}", group).andExpect(status().isNotFound());
        getAs(kasun, "/api/family-members/{id}", fatherSlot)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isRegisteredUser").value(false))
                .andExpect(jsonPath("$.displayName").value("Thaththa Perera"));
        getAs(kasun, "/api/family-groups/{id}/relationships", group).andExpect(jsonPath("$", hasSize(1)));
        assertThat(auditCount(group, "MEMBER_LEFT")).isEqualTo(1);
    }
}
