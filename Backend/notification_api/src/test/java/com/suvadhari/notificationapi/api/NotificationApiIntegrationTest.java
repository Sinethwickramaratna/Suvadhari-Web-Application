package com.suvadhari.notificationapi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.notificationapi.support.ApiTestSupport;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class NotificationApiIntegrationTest extends ApiTestSupport {

    final UUID nimal = UUID.randomUUID();
    final UUID kasun = UUID.randomUUID();

    // --- creating (other services) ---------------------------------------------------------------

    @Test
    void servicesCreateNotifications_andARetryWithTheSameDedupeKeyIsANoOp() throws Exception {
        Map<String, Object> body = notification(nimal, "Family network invitation");
        body.put("referenceType", "FAMILY_INVITATION");
        body.put("referenceId", "inv-1");
        body.put("dedupeKey", "outbox-42");

        String id = read(send(body).andExpect(status().isCreated()), "$.id");
        send(body).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));

        assertThat(jdbc.queryForObject("select count(*) from notifications", Long.class)).isEqualTo(1);
        as(token(nimal, "PATIENT"), get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].type").value("FAMILY_INVITATION_RECEIVED"))
                .andExpect(jsonPath("$.items[0].category").value("FAMILY"))
                .andExpect(jsonPath("$.items[0].title").value("Family network invitation"))
                .andExpect(jsonPath("$.items[0].link").value("/family-members"))
                .andExpect(jsonPath("$.items[0].referenceId").value("inv-1"))
                .andExpect(jsonPath("$.items[0].isRead").value(false))
                .andExpect(jsonPath("$.items[0].isResolved").value(false));
    }

    @Test
    void invalidNotificationsAreRejected() throws Exception {
        for (String link : List.of("https://evil.example", "//evil.example", "/\\evil.example", "javascript:alert(1)")) {
            Map<String, Object> body = notification(nimal, "x");
            body.put("link", link);
            send(body).andExpect(status().isBadRequest());
        }
        Map<String, Object> badType = notification(nimal, "x");
        badType.put("type", "not a type");
        send(badType).andExpect(status().isBadRequest());
        Map<String, Object> badCategory = notification(nimal, "x");
        badCategory.put("category", "GOSSIP");
        send(badCategory).andExpect(status().isBadRequest());
        Map<String, Object> halfReference = notification(nimal, "x");
        halfReference.put("referenceType", "FAMILY_INVITATION");
        send(halfReference).andExpect(status().isBadRequest());
        Map<String, Object> noTitle = notification(nimal, " ");
        send(noTitle).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from notifications", Long.class)).isZero();
    }

    @Test
    void theInternalEndpointNeedsTheServiceKey_userTokensAreNotEnough() throws Exception {
        String body = json.writeValueAsString(notification(nimal, "x"));
        mvc.perform(post("/internal/notifications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/internal/notifications").header("X-Internal-Api-Key", "wrong")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        mvc.perform(post("/internal/notifications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token(nimal, "PATIENT"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        // ...and the key opens nothing outside /internal.
        mvc.perform(get("/api/notifications").header("X-Internal-Api-Key", internalKey)).andExpect(status().isUnauthorized());
    }

    // --- reading (users) -------------------------------------------------------------------------

    @Test
    void everyoneSeesOnlyTheirOwnNotifications_inAnyRole() throws Exception {
        String forNimal = read(send(notification(nimal, "For Nimal")), "$.id");
        UUID doctor = UUID.randomUUID();
        send(notification(doctor, "For the doctor"));

        as(token(nimal, "PATIENT"), get("/api/notifications"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("For Nimal"));
        as(token(doctor, "DOCTOR"), get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title").value("For the doctor"));

        // Someone else's notification "does not exist".
        String kasunToken = token(kasun, "PATIENT");
        as(kasunToken, post("/api/notifications/{id}/read", forNimal)).andExpect(status().isNotFound());
        as(kasunToken, delete("/api/notifications/{id}", forNimal)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select read_at is null and dismissed_at is null from notifications where id = ?::uuid",
                Boolean.class, forNimal)).isTrue();

        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void readUnreadAndClearing() throws Exception {
        String a = read(send(notification(nimal, "A")), "$.id");
        send(notification(nimal, "B"));
        send(notification(nimal, "C"));
        String t = token(nimal, "PATIENT");

        as(t, get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(3));
        as(t, post("/api/notifications/{id}/read", a)).andExpect(status().isOk()).andExpect(jsonPath("$.isRead").value(true));
        as(t, get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(2));
        as(t, get("/api/notifications?unreadOnly=true")).andExpect(jsonPath("$.items", hasSize(2)));

        as(t, post("/api/notifications/read-all")).andExpect(jsonPath("$.updated").value(2));
        as(t, get("/api/notifications/unread-count")).andExpect(jsonPath("$.count").value(0));

        as(t, delete("/api/notifications/{id}", a)).andExpect(status().isNoContent());
        as(t, get("/api/notifications")).andExpect(jsonPath("$.items", hasSize(2)));
        as(t, post("/api/notifications/clear")).andExpect(jsonPath("$.removed").value(2));
        as(t, get("/api/notifications")).andExpect(jsonPath("$.items", hasSize(0)));
        // Removed from the feed, not deleted.
        assertThat(jdbc.queryForObject("select count(*) from notifications", Long.class)).isEqualTo(3);
    }

    @Test
    void resolvingMarksTheNotificationsDone() throws Exception {
        Map<String, Object> body = notification(nimal, "Invitation");
        body.put("referenceType", "FAMILY_INVITATION");
        body.put("referenceId", "inv-7");
        send(body);

        mvc.perform(post("/internal/notifications/resolve").header("X-Internal-Api-Key", internalKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"source\":\"family_api\",\"referenceType\":\"FAMILY_INVITATION\",\"referenceId\":\"inv-7\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolved").value(1));

        as(token(nimal, "PATIENT"), get("/api/notifications"))
                .andExpect(jsonPath("$.unreadCount").value(0))
                .andExpect(jsonPath("$.items[0].isResolved").value(true))
                .andExpect(jsonPath("$.items[0].isRead").value(true));
    }

    @Test
    void feedIsNewestFirst_andPagesWithACursor() throws Exception {
        for (int i = 1; i <= 5; i++) {
            send(notification(nimal, "N" + i));
        }
        String t = token(nimal, "PATIENT");
        var first = as(t, get("/api/notifications?limit=2"))
                .andExpect(jsonPath("$.items[*].title").value(org.hamcrest.Matchers.contains("N5", "N4")))
                .andExpect(jsonPath("$.unreadCount").value(5));
        String cursor = read(first, "$.nextCursor");
        var second = as(t, get("/api/notifications?limit=2&before={c}", cursor))
                .andExpect(jsonPath("$.items[*].title").value(org.hamcrest.Matchers.contains("N3", "N2")));
        as(t, get("/api/notifications?limit=2&before={c}", read(second, "$.nextCursor")))
                .andExpect(jsonPath("$.items[*].title").value(org.hamcrest.Matchers.contains("N1")))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());
        as(t, get("/api/notifications?before=garbage")).andExpect(status().isBadRequest());
    }

    @Test
    void livesInItsOwnSchema_andLeavesPublicAlone() {
        assertThat(jdbc.queryForList("select table_name from information_schema.tables where table_schema = 'notification' order by 1",
                String.class)).containsExactly("flyway_schema_history", "notifications");
        assertThat(jdbc.queryForObject("select count(*) from public.notifications", Long.class)).isZero();
        assertThat(jdbc.queryForList("select description from public.flyway_schema_history", String.class))
                .containsExactly("core schema (admin_api)");
    }
}
