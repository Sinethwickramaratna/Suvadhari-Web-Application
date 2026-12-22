package com.suvadhari.familyapi.directory;

import java.net.http.HttpClient;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.security.InternalApiKeyFilter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * {@link UserDirectory} backed by admin_api's internal directory endpoints:
 * <pre>
 * POST /internal/directory/users/lookup     {userIds: [...]}  -> [profile...]
 * GET  /internal/directory/patients/{id}                      -> profile | 404
 * </pre>
 * authenticated with admin_api's INTERNAL_API_KEY. Short timeouts: the family tree must not hang
 * because admin_api is slow.
 */
@Component
public class AdminApiUserDirectory implements UserDirectory {

    /** admin_api caps one lookup at this many ids. */
    static final int MAX_IDS_PER_LOOKUP = 500;

    private final RestClient client;

    @Autowired
    public AdminApiUserDirectory(AppProperties properties) {
        this(properties, RestClient.builder().requestFactory(requestFactory(properties.adminApi())));
    }

    /** Also used by tests, with a builder bound to a mock server. */
    AdminApiUserDirectory(AppProperties properties, RestClient.Builder builder) {
        AppProperties.AdminApi adminApi = properties.adminApi();
        RestClient.Builder configured = builder.baseUrl(adminApi.baseUrl());
        if (adminApi.internalApiKey() != null && !adminApi.internalApiKey().isBlank()) {
            configured = configured.defaultHeader(InternalApiKeyFilter.HEADER, adminApi.internalApiKey());
        }
        this.client = configured.build();
    }

    private static JdkClientHttpRequestFactory requestFactory(AppProperties.AdminApi adminApi) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(adminApi.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(adminApi.readTimeout());
        return factory;
    }

    @Override
    public Map<UUID, DirectoryProfile> findByUserIds(Collection<UUID> userIds) {
        List<UUID> ids = userIds.stream().distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            return chunks(ids).stream()
                    .flatMap(chunk -> Arrays.stream(lookup(chunk)))
                    .collect(Collectors.toUnmodifiableMap(DirectoryProfile::userId, Function.identity(), (a, b) -> a));
        } catch (RestClientException e) {
            throw new DirectoryUnavailableException("admin_api user lookup failed", e);
        }
    }

    private DirectoryProfile[] lookup(List<UUID> chunk) {
        DirectoryProfile[] found = client.post()
                .uri("/internal/directory/users/lookup")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LookupRequest(chunk))
                .retrieve()
                .body(DirectoryProfile[].class);
        return found == null ? new DirectoryProfile[0] : found;
    }

    @Override
    public Optional<DirectoryProfile> findByPatientId(String patientId) {
        try {
            return Optional.ofNullable(client.get()
                    .uri("/internal/directory/patients/{patientId}", patientId)
                    .retrieve()
                    .body(DirectoryProfile.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new DirectoryUnavailableException("admin_api patient lookup failed", e);
        }
    }

    private static List<List<UUID>> chunks(List<UUID> ids) {
        if (ids.size() <= MAX_IDS_PER_LOOKUP) {
            return List.of(ids);
        }
        return java.util.stream.IntStream.range(0, (ids.size() + MAX_IDS_PER_LOOKUP - 1) / MAX_IDS_PER_LOOKUP)
                .mapToObj(i -> ids.subList(i * MAX_IDS_PER_LOOKUP, Math.min(ids.size(), (i + 1) * MAX_IDS_PER_LOOKUP)))
                .toList();
    }

    record LookupRequest(List<UUID> userIds) {
    }
}
