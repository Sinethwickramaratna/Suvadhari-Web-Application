package com.suvadhari.adminapi.repository;

import java.util.List;
import java.util.UUID;

import com.suvadhari.adminapi.entity.postgresql.DoctorHospital;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorHospitalRepository extends JpaRepository<DoctorHospital, UUID> {

    List<DoctorHospital> findByDoctorIdOrderByStartDate(UUID doctorId);
}
