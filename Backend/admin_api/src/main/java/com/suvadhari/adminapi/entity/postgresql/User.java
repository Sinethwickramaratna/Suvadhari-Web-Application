package com.suvadhari.adminapi.entity.postgresql;

import java.time.LocalDate;
import java.util.UUID;

import com.suvadhari.adminapi.model.Gender;
import com.suvadhari.adminapi.model.UserStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The person behind an account, for every role. Credentials are in {@link UserAuth};
 * roles in {@link UserRole}. The national ID is only ever stored encrypted.
 */
@Entity
@Table(name = "users")
public class User extends AuditedEntity<UUID> {

    @Id
    @Column(name = "user_id")
    private UUID id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "legal_full_name", nullable = false, length = 200)
    private String legalFullName;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "phone_number", nullable = false, length = 30)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "residential_address", nullable = false, columnDefinition = "text")
    private String residentialAddress;

    @Column(name = "province_id", nullable = false)
    private Short provinceId;

    @Column(name = "district_id", nullable = false)
    private Short districtId;

    @Column(name = "national_id_encrypted", nullable = false, columnDefinition = "text")
    private String nationalIdEncrypted;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_status", nullable = false, length = 20)
    private UserStatus status = UserStatus.ACTIVE;

    protected User() {
    }

    public User(UUID id, String firstName, String lastName, String legalFullName, String email, String phoneNumber,
                Gender gender, LocalDate dateOfBirth, String residentialAddress, Short provinceId, Short districtId,
                String nationalIdEncrypted) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.legalFullName = legalFullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.gender = gender;
        this.dateOfBirth = dateOfBirth;
        this.residentialAddress = residentialAddress;
        this.provinceId = provinceId;
        this.districtId = districtId;
        this.nationalIdEncrypted = nationalIdEncrypted;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getLegalFullName() {
        return legalFullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Gender getGender() {
        return gender;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getResidentialAddress() {
        return residentialAddress;
    }

    public Short getProvinceId() {
        return provinceId;
    }

    public Short getDistrictId() {
        return districtId;
    }

    public String getNationalIdEncrypted() {
        return nationalIdEncrypted;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }
}
