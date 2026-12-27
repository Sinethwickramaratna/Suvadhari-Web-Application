package com.suvadhari.familyapi.directory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.model.Gender;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** The wire contract with admin_api's /internal/directory endpoints (see admin_api InternalDirectoryController). */
class AdminApiUserDirectoryTest {

    private MockRestServiceServer server;
    private AdminApiUserDirectory directory;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt("x".repeat(32), "suvadhari"),
                new AppProperties.Cors(List.of("http://localhost")),
                new AppProperties.Internal(null),
                new AppProperties.AdminApi("http://admin-api", "the-key", Duration.ofSeconds(1), Duration.ofSeconds(1)),
                new AppProperties.NotificationApi("http://notification-api", "k", Duration.ofSeconds(1), Duration.ofSeconds(1),
                        false, Duration.ofSeconds(3), 3),
                new AppProperties.Family(10, 1, Duration.ofDays(1), 4));
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        directory = new AdminApiUserDirectory(properties, builder);
    }

    @Test
    void looksUpUsersInOneBatchWithTheServiceKey() {
        UUID id = UUID.fromString("7d0c1f4e-3a52-4d55-9a7e-2b1c0f6d8e11");
        server.expect(requestTo("http://admin-api/internal/directory/users/lookup"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Api-Key", "the-key"))
                .andExpect(content().json("{\"userIds\":[\"" + id + "\"]}"))
                .andRespond(withSuccess("""
                        [{"userId":"%s","patientId":"NP1965001001P","firstName":"Nimal","lastName":"Perera",
                          "gender":"MALE","active":true}]
                        """.formatted(id), MediaType.APPLICATION_JSON));

        Map<UUID, DirectoryProfile> found = directory.findByUserIds(List.of(id, id));

        assertThat(found).containsOnlyKeys(id);
        DirectoryProfile nimal = found.get(id);
        assertThat(nimal.displayName()).isEqualTo("Nimal Perera");
        assertThat(nimal.gender()).isEqualTo(Gender.MALE);
        assertThat(nimal.active()).isTrue();
        server.verify();
    }

    @Test
    void unknownPatientIdIsEmpty_andAnOutageIsReportedAsUnavailable() {
        server.expect(requestTo("http://admin-api/internal/directory/patients/ZZ1990999999P"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("http://admin-api/internal/directory/patients/AP1995519001P"))
                .andRespond(withServerError());

        assertThat(directory.findByPatientId("ZZ1990999999P")).isEmpty();
        assertThatThrownBy(() -> directory.findByPatientId("AP1995519001P"))
                .isInstanceOf(DirectoryUnavailableException.class);
        server.verify();
    }

    @Test
    void noCallForAnEmptyLookup() {
        assertThat(directory.findByUserIds(List.of())).isEmpty();
        server.verify();
    }
}
