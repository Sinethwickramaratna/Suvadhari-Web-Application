package com.suvadhari.notificationapi.common.error;

import java.util.Map;

/**
 * Error body for every failed request, the same shape admin_api uses. {@code message} is what
 * the client shows; {@code errors} maps field names to problems when validation fails.
 */
public record ErrorResponse(String message, Map<String, String> errors) {

    public static ErrorResponse of(String message) {
        return new ErrorResponse(message, null);
    }
}
