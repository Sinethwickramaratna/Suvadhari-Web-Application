package com.suvadhari.notificationapi.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** "The thing behind these notifications was dealt with", e.g. an invitation was answered or withdrawn. */
public record ResolveRequest(
        @NotBlank @Size(max = 40) String source,
        @NotBlank @Size(max = 60) String referenceType,
        @NotBlank @Size(max = 100) String referenceId) {
}
