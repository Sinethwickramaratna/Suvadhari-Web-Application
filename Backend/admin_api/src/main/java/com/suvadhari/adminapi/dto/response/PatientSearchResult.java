package com.suvadhari.adminapi.dto.response;

import com.suvadhari.adminapi.model.PatientMatch;

public record PatientSearchResult(String patientId, String firstName, String lastName, String fullName) {

    public static PatientSearchResult from(PatientMatch m) {
        return new PatientSearchResult(m.patientId(), m.firstName(), m.lastName(), m.fullName());
    }
}
