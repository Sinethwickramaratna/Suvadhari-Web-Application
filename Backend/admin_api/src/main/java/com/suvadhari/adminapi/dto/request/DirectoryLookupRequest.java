package com.suvadhari.adminapi.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DirectoryLookupRequest(
        @NotNull(message = "userIds is required")
        @Size(max = 500, message = "At most 500 user ids per lookup") List<@NotNull UUID> userIds) {
}
