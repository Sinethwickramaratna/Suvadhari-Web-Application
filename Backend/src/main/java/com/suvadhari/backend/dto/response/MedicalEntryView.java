package com.suvadhari.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.suvadhari.backend.entity.mongodb.PatientObservation.MedicalEntry;
import com.suvadhari.backend.model.MedicalEntryKind;

public record MedicalEntryView(String entryId, MedicalEntryKind kind, UUID typeId, String typeName, String name,
                               Instant createdAt) {

    public static MedicalEntryView from(MedicalEntry e) {
        return new MedicalEntryView(e.entryId(), e.kind(), e.typeId(), e.typeName(), e.name(), e.createdAt());
    }
}
