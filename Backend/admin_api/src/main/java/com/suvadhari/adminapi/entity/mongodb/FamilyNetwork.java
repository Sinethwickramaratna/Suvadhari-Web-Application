package com.suvadhari.adminapi.entity.mongodb;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** The family members a patient has linked, keyed by the patient's patient_id. */
@Document(collection = "family_networks")
public class FamilyNetwork extends AuditedDocument {

    @Id
    private String patientId;

    private List<Member> members = new ArrayList<>();

    protected FamilyNetwork() {
    }

    public FamilyNetwork(String patientId) {
        this.patientId = patientId;
    }

    public record Member(
            @Field("patient_id") String patientId,
            String relationship,
            @Field("added_at") Instant addedAt,
            @Field("added_by") UUID addedBy) {
    }

    public boolean contains(String memberPatientId) {
        return members.stream().anyMatch(m -> m.patientId().equals(memberPatientId));
    }

    public void add(Member member) {
        members.add(member);
    }

    public boolean remove(String memberPatientId) {
        return members.removeIf(m -> m.patientId().equals(memberPatientId));
    }

    public String getPatientId() {
        return patientId;
    }

    public List<Member> getMembers() {
        return members;
    }
}
