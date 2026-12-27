package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.notification.NotificationSender;
import com.suvadhari.familyapi.service.FamilyInvitationService;
import com.suvadhari.familyapi.support.ApiTestSupport;
import com.suvadhari.familyapi.support.RecordingNotificationSender.Delivery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Invitation events become notifications: the invitee hears about the invitation, and the inviter
 * hears whether it was accepted, declined or expired. They go through the transactional outbox.
 */
class FamilyNotificationIntegrationTest extends ApiTestSupport {

    @Autowired FamilyInvitationService invitationService;

    Patient kasun;
    Patient nimal;
    UUID group;
    UUID me;
    UUID fatherSlot;

    @BeforeEach
    void kasunAddsHisFather() throws Exception {
        kasun = patient("Kasun", "Perera", Gender.MALE);
        nimal = patient("Nimal", "Perera", Gender.MALE);
        UUID[] created = createGroup(kasun, "Perera family");
        group = created[0];
        me = created[1];
        fatherSlot = addRelative(kasun, group, "Thaththa", "FATHER", me, "BIOLOGICAL");
    }

    private String invite() throws Exception {
        return read(postAs(kasun, Map.of("familyMemberId", fatherSlot, "patientId", nimal.patientId()),
                "/api/family-invitations").andExpect(status().isCreated()), "$.id");
    }

    private List<Delivery> since(int index) {
        List<Delivery> all = deliverNotifications();
        return all.subList(index, all.size());
    }

    @Test
    void theInviteeIsNotifiedOfTheInvitation() throws Exception {
        String invitation = invite();

        List<Delivery> sent = deliverNotifications();
        assertThat(sent).hasSize(1);
        Delivery n = sent.get(0);
        assertThat(n.kind()).isEqualTo("NOTIFY");
        assertThat(n.get("recipientUserId")).isEqualTo(nimal.userId().toString());
        assertThat(n.get("source")).isEqualTo("family_api");
        assertThat(n.get("type")).isEqualTo("FAMILY_INVITATION_RECEIVED");
        assertThat(n.get("category")).isEqualTo("FAMILY");
        assertThat(n.get("title")).isEqualTo("Family network invitation");
        assertThat(n.get("body")).isEqualTo("Kasun Perera invited you to join “Perera family” as their father.");
        assertThat(n.get("link")).isEqualTo("/family-members");
        assertThat(n.get("referenceType")).isEqualTo("FAMILY_INVITATION");
        assertThat(n.get("referenceId")).isEqualTo(invitation);
        assertThat(n.get("dedupeKey")).isNotNull();
        // Delivered once: the next run has nothing to do.
        assertThat(deliverNotifications()).hasSize(1);
    }

    @Test
    void acceptingTellsTheInviter_andClosesTheInviteesNotification() throws Exception {
        String invitation = invite();
        int before = deliverNotifications().size();

        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());

        List<Delivery> sent = since(before);
        assertThat(sent).extracting(Delivery::kind).containsExactly("RESOLVE", "NOTIFY"); // in this order
        assertThat(sent.get(0).payload()).containsEntry("referenceType", "FAMILY_INVITATION").containsEntry("referenceId", invitation);
        Delivery accepted = sent.get(1);
        assertThat(accepted.get("recipientUserId")).isEqualTo(kasun.userId().toString());
        assertThat(accepted.get("type")).isEqualTo("FAMILY_INVITATION_ACCEPTED");
        assertThat(accepted.get("title")).isEqualTo("Invitation accepted");
        assertThat(accepted.get("body"))
                .isEqualTo("Nimal Perera accepted your invitation to “Perera family” and is now linked as Thaththa Perera.");
        assertThat(accepted.get("link")).isEqualTo("/family-members?group=" + group);
        // Points at the network, not the invitation, so resolving the invitation never touches it.
        assertThat(accepted.get("referenceType")).isEqualTo("FAMILY_GROUP");
    }

    @Test
    void decliningTellsTheInviter_withoutRevealingTheAccountHoldersName() throws Exception {
        String invitation = invite();
        int before = deliverNotifications().size();

        postAs(nimal, null, "/api/family-invitations/{id}/reject", invitation).andExpect(status().isOk());

        List<Delivery> sent = since(before);
        assertThat(sent).extracting(Delivery::kind).containsExactly("RESOLVE", "NOTIFY");
        Delivery declined = sent.get(1);
        assertThat(declined.get("recipientUserId")).isEqualTo(kasun.userId().toString());
        assertThat(declined.get("type")).isEqualTo("FAMILY_INVITATION_DECLINED");
        assertThat(declined.get("body")).isEqualTo(
                "Your invitation for Thaththa Perera in “Perera family” was declined. They stay unlinked in the family network.");
        assertThat((String) declined.get("body")).doesNotContain("Nimal");
    }

    @Test
    void withdrawingOrRemovingTheMemberOnlyClosesTheInviteesNotification() throws Exception {
        String first = invite();
        int before = deliverNotifications().size();
        postAs(kasun, null, "/api/family-invitations/{id}/cancel", first).andExpect(status().isOk());
        assertThat(since(before)).singleElement()
                .satisfies(d -> assertThat(d.payload()).containsEntry("referenceId", first))
                .extracting(Delivery::kind).isEqualTo("RESOLVE");

        String second = invite();
        before = deliverNotifications().size();
        deleteAs(kasun, "/api/family-members/{id}", fatherSlot).andExpect(status().isOk());
        assertThat(since(before)).singleElement()
                .satisfies(d -> assertThat(d.payload()).containsEntry("referenceId", second))
                .extracting(Delivery::kind).isEqualTo("RESOLVE");
    }

    @Test
    void expiryTellsTheInviter() throws Exception {
        String invitation = invite();
        int before = deliverNotifications().size();
        jdbc.update("update family_invitations set expires_at = now() - interval '1 minute' where id = ?::uuid", invitation);

        assertThat(invitationService.expireOverdue()).isEqualTo(1);

        List<Delivery> sent = since(before);
        assertThat(sent).extracting(Delivery::kind).containsExactly("RESOLVE", "NOTIFY");
        assertThat(sent.get(1).get("type")).isEqualTo("FAMILY_INVITATION_EXPIRED");
        assertThat(sent.get(1).get("recipientUserId")).isEqualTo(kasun.userId().toString());
        assertThat(sent.get(1).get("body")).isEqualTo("Your invitation for Thaththa Perera in “Perera family” expired without a reply. "
                + "You can send a new one from the family network.");
    }

    @Test
    void nothingIsQueuedForAChangeThatWasRolledBack() throws Exception {
        addRelative(kasun, group, "Amma", "MOTHER", me, "BIOLOGICAL");
        // A third biological parent is rejected, together with the invitation in the same request.
        postAs(kasun, Map.of("firstName", "Extra", "relation", "FATHER", "relativeOfMemberId", me,
                "parentageType", "BIOLOGICAL", "invitePatientId", nimal.patientId()), "/api/family-groups/{id}/members", group)
                .andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from notification_outbox", Long.class)).isZero();
        assertThat(deliverNotifications()).isEmpty();
    }

    @Test
    void aFailedDeliveryIsRetriedLater_inOrder_withTheSameDedupeKey() throws Exception {
        notificationsSent.failWhen(d -> new IllegalStateException("notification_api is down"));
        String invitation = invite();
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invitation).andExpect(status().isOk());

        assertThat(deliverNotifications()).isEmpty();
        Map<String, Object> head = jdbc.queryForMap("select status, attempts, last_error, next_attempt_at > now() as later "
                + "from notification_outbox order by seq limit 1");
        assertThat(head).containsEntry("status", "PENDING").containsEntry("attempts", 1).containsEntry("later", true);
        assertThat((String) head.get("last_error")).contains("notification_api is down");
        // The ones behind it were not tried at all: order is kept.
        assertThat(jdbc.queryForObject("select count(*) from notification_outbox where attempts = 0", Long.class)).isEqualTo(2);

        // notification_api is back; the retry time has come.
        notificationsSent.failWhen(d -> null);
        jdbc.update("update notification_outbox set next_attempt_at = now() where status = 'PENDING'");
        List<Delivery> sent = deliverNotifications();
        assertThat(sent).extracting(d -> d.get("type") == null ? d.kind() : d.get("type"))
                .containsExactly("FAMILY_INVITATION_RECEIVED", "RESOLVE", "FAMILY_INVITATION_ACCEPTED");
        String dedupe = jdbc.queryForObject("select payload->>'dedupeKey' from notification_outbox order by seq limit 1", String.class);
        assertThat(sent.get(0).get("dedupeKey")).isEqualTo(dedupe);
        assertThat(jdbc.queryForObject("select count(*) from notification_outbox where status = 'SENT'", Long.class)).isEqualTo(3);
    }

    @Test
    void anInvalidNotificationIsGivenUpOn_andDoesNotBlockTheOthers() throws Exception {
        notificationsSent.failWhen(d -> "FAMILY_INVITATION_RECEIVED".equals(d.get("type"))
                ? new NotificationSender.PermanentFailure("400 Bad Request", null) : null);
        String invitation = invite();
        postAs(nimal, null, "/api/family-invitations/{id}/reject", invitation).andExpect(status().isOk());

        assertThat(deliverNotifications()).extracting(Delivery::kind).containsExactly("RESOLVE", "NOTIFY");
        assertThat(jdbc.queryForObject("select status from notification_outbox order by seq limit 1", String.class))
                .isEqualTo("FAILED");
    }

    @Test
    void aLinkedMemberWhoIsRemovedIsTold() throws Exception {
        postAs(nimal, null, "/api/family-invitations/{id}/accept", invite()).andExpect(status().isOk());
        int before = deliverNotifications().size();

        deleteAs(kasun, "/api/family-members/{id}", fatherSlot).andExpect(status().isOk());

        assertThat(since(before)).singleElement().satisfies(n -> {
            assertThat(n.kind()).isEqualTo("NOTIFY");
            assertThat(n.get("recipientUserId")).isEqualTo(nimal.userId().toString());
            assertThat(n.get("type")).isEqualTo("FAMILY_MEMBER_REMOVED");
            assertThat(n.get("title")).isEqualTo("Removed from a family network");
            assertThat(n.get("body")).isEqualTo("Kasun Perera removed you from the family network “Perera family”. "
                    + "Your CHMS account and medical records are not affected.");
            assertThat(n.get("referenceType")).isEqualTo("FAMILY_GROUP");
        });
    }

    @Test
    void removingAnUnlinkedRelative_orLeaving_notifiesNobody() throws Exception {
        int before = deliverNotifications().size();
        UUID cousin = addPerson(kasun, group, "Tharindu", "MALE");
        deleteAs(kasun, "/api/family-members/{id}", cousin).andExpect(status().isOk());
        assertThat(since(before)).isEmpty();

        postAs(nimal, null, "/api/family-invitations/{id}/accept", invite()).andExpect(status().isOk());
        before = deliverNotifications().size();
        deleteAs(nimal, "/api/family-members/{id}", fatherSlot).andExpect(status().isOk()); // Nimal leaves
        assertThat(since(before)).isEmpty();
    }

    @Test
    void notificationsCarryRelationshipInformationOnly() throws Exception {
        invite();
        Delivery n = deliverNotifications().get(0);
        assertThat(n.payload().keySet()).containsExactlyInAnyOrder("source", "recipientUserId", "type", "category", "title",
                "body", "link", "referenceType", "referenceId", "dedupeKey");
        assertThat(n.payload().toString().toLowerCase()).doesNotContain("allerg", "diagnos", "condition", "medication",
                "blood", nimal.patientId().toLowerCase());
    }
}
