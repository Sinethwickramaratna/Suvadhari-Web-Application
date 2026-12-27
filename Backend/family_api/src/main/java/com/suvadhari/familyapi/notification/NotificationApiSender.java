package com.suvadhari.familyapi.notification;

import java.net.http.HttpClient;

import com.suvadhari.familyapi.config.AppProperties;
import com.suvadhari.familyapi.security.InternalApiKeyFilter;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * {@link NotificationSender} for notification_api's internal endpoints:
 * {@code POST /internal/notifications} and {@code POST /internal/notifications/resolve}.
 */
@Component
public class NotificationApiSender implements NotificationSender {

    private final RestClient client;

    public NotificationApiSender(AppProperties properties) {
        AppProperties.NotificationApi api = properties.notificationApi();
        HttpClient http = HttpClient.newBuilder().connectTimeout(api.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(api.readTimeout());
        RestClient.Builder builder = RestClient.builder().requestFactory(factory).baseUrl(api.baseUrl());
        if (api.internalApiKey() != null && !api.internalApiKey().isBlank()) {
            builder = builder.defaultHeader(InternalApiKeyFilter.HEADER, api.internalApiKey());
        }
        this.client = builder.build();
    }

    @Override
    public void send(String kind, String payloadJson) {
        String path = NotificationOutbox.RESOLVE.equals(kind) ? "/internal/notifications/resolve" : "/internal/notifications";
        try {
            client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(payloadJson).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            // 400: the notification itself is invalid, retrying will not help. 401/403/404/429: keep retrying
            // (a missing key or a not-yet-deployed service can be fixed).
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST || e.getStatusCode() == HttpStatus.UNPROCESSABLE_ENTITY) {
                throw new PermanentFailure("notification_api rejected the notification: " + e.getStatusCode(), e);
            }
            throw e;
        }
    }
}
