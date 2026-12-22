package com.suvadhari.adminapi.entity.postgresql;

import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.adminapi.model.EmploymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One hospital a doctor works at: a doctor has one row per hospital. */
@Entity
@Table(name = "doctor_hospitals")
public class DoctorHospital extends AuditedEntity<UUID> {

    @Id
    @Column(name = "doctor_hospital_id")
    private UUID id;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "hospital_id", nullable = false)
    private UUID hospitalId;

    @Column(nullable = false, length = 100)
    private String position;

    @Column(name = "department_id")
    private UUID departmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status", nullable = false, length = 20)
    private EmploymentStatus employmentStatus = EmploymentStatus.ACTIVE;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    protected DoctorHospital() {
    }

    public DoctorHospital(UUID doctorId, UUID hospitalId, String position, UUID departmentId, LocalDate startDate) {
        this.id = UUID.randomUUID();
        this.doctorId = doctorId;
        this.hospitalId = hospitalId;
        this.position = position;
        this.departmentId = departmentId;
        this.startDate = startDate;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getDoctorId() {
        return doctorId;
    }

    public UUID getHospitalId() {
        return hospitalId;
    }

    public String getPosition() {
        return position;
    }

    public UUID getDepartmentId() {
        return departmentId;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }
}
