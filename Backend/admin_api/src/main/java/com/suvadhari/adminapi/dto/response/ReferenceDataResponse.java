package com.suvadhari.adminapi.dto.response;

import java.util.List;
import java.util.UUID;

/** Everything the sign-up and profile forms need for their dropdowns. */
public record ReferenceDataResponse(
        List<ProvinceOption> provinces,
        List<Option> specialities,
        List<Option> departments,
        List<Option> hospitalRoles,
        List<Option> allergyTypes,
        List<Option> medicalConditionTypes,
        List<String> bloodTypes) {

    public record ProvinceOption(Short id, String name, List<DistrictOption> districts) {
    }

    public record DistrictOption(Short id, String name) {
    }

    public record Option(UUID id, String name) {
    }
}
