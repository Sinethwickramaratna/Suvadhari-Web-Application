# admin_api (Spring Boot microservice)

The `admin_api` microservice of the Suvadhari platform (Spring Boot 4.2 / Java 17). It manages user
accounts: registration with e-mail verification, login, access and refresh tokens, password reset,
roles and the user list. It also still serves the patient, hospital and reference-data endpoints
below until they move into their own services (see [../README.md](../README.md)).

- Folder: `Web/Backend/admin_api`
- Main class: `com.suvadhari.adminapi.AdminApiApplication`
- Maven artifact / jar: `admin-api` / `target/admin-api.jar`
- Port: `ADMIN_API_PORT` (default 5000; the old `BACKEND_PORT` name still works)

Access tokens are HS256 JWTs signed with `JWT_SECRET` (issuer `suvadhari`). Another service can
check them by using the same secret and issuer, so it does not need to call this service on every request.

## Polyglot persistence

| Store | Holds | Why |
|---|---|---|
| PostgreSQL | users, credentials, roles, role profiles, hospitals, Sri Lankan reference data, sign-up codes | Fixed structure: foreign keys, unique constraints, transactions |
| MongoDB | `patient_observations`, `pharmacy_profiles`, `family_networks` | Document-shaped data: growing reading histories and point lists |

Flyway creates and versions the PostgreSQL schema (`src/main/resources/db/migration`):
`V1__core_schema.sql` holds the tables and `V2__reference_data.sql` the provinces, districts, roles,
specialities, departments, hospital roles, and allergy / condition types.

### PostgreSQL tables

| Table | Key columns |
|---|---|
| `users` | `user_id`, names, `email` (unique), phone, gender, `date_of_birth`, address, `province_id`, `district_id`, `national_id_encrypted`, `user_status` |
| `user_auth` | `user_id` (unique), `user_name` (unique), `password_hash` (BCrypt), refresh-token hash and expiry, `last_login_at` |
| `roles`, `user_roles` | role names; which user has which role (`assigned_at`, `status`) |
| `patient_profiles` | `patient_id` (generated, see below), `user_id` |
| `doctor_profiles` | `doctor_id`, `user_id`, `medical_license_id` (unique), `speciality_id`, `current_position`, `verification_status` |
| `doctor_hospitals` | one row per hospital a doctor works at: `position`, `department_id`, `employment_status`, `start_date`, `end_date` |
| `hospital_staff_profiles` | staff (ADMIN role): `staff_id` (unique per hospital), `hospital_id`, `hospital_role_id` |
| `hospitals` | name, address, province, district, phone, email, `latitude`, `longitude` |
| `provinces`, `districts` | Sri Lanka's 9 provinces and 25 districts (official census codes as ids) |
| `specialities`, `departments`, `hospital_roles`, `allergy_types`, `medical_condition_types` | reference lists |
| `pending_registrations`, `verification_codes` | sign-ups waiting for their e-mail code |

Every table and every MongoDB document has `created_at`, `updated_at`, `created_by` and `updated_by`.
They are filled in automatically. The user is the signed-in caller, or the new user during
self-registration; NULL means the system wrote it (seed data, housekeeping).

A district must belong to the chosen province. This is enforced by a composite foreign key.

### Patient ID

13 characters, e.g. `AP1995519001P`:

| Part | Meaning |
|---|---|
| `AP` | first letter of the first name + first letter of the last name (non-Latin letters become `X`) |
| `1995` | birth year |
| `519` | days from the date of birth to the registration date (Sri Lanka time), mod 1000 |
| `001` | number of existing patient IDs with the same first 9 characters, + 1 (gender is not used) |
| `P` | patient |

Registrations with the same prefix are serialised with a PostgreSQL advisory lock. If an ID with
that number is still in use (after a deletion), the next free number is taken.

### National ID

The NIC number is encrypted with AES-256-GCM before it is stored. The key is
`NATIONAL_ID_ENCRYPTION_KEY` (base64 of 32 random bytes, e.g. `openssl rand -base64 32`).
**Back the key up and never change it once data exists**, or the stored numbers can no longer be read.
Passwords are hashed with BCrypt, which is one-way by design.

### MongoDB documents

- `patient_observations` (`_id` = patient ID): `blood_type`, `weight_readings` and `height_readings`
  (each `{value, unit, measured_at, …}`, full history kept, latest = current), and `medical_entries`
  (each `{kind: ALLERGY|MEDICAL_CONDITION, type_id, type_name, name, …}`).
- `pharmacy_profiles` (`_id` = user id): pharmacy name and licence number (unique).
- `family_networks` (`_id` = patient ID): linked family members with their relationship.

The registration transaction writes the MongoDB document last. If the PostgreSQL commit fails, the document is deleted again.

## Run locally

1. Create the database once (psql or pgAdmin): `CREATE DATABASE suvadhari;`
2. Fill in `POSTGRES_PASSWORD` and `NATIONAL_ID_ENCRYPTION_KEY` in `.env` (see `.env.example` for every setting).
3. From this folder: `mvn spring-boot:run` (or `mvn package` then `java -jar target/admin-api.jar`).
   The API listens on `ADMIN_API_PORT` (5000). Tables and reference data are created on first start.
   `SEED_HOSPITALS=true` (the default) adds any hospital from `seed/hospitals.json` that is missing.
   The seeded coordinates are approximate (town or hospital-site level) and should be checked before they are used for maps or distances.

For local development without SMTP, `MAIL_ENABLED=false` writes verification codes to the log instead of e-mailing them.

With Docker: `docker compose up --build` from `Web/` (PostgreSQL and MongoDB run on the host).

Tests: `mvn test`. They use an embedded PostgreSQL and mock the MongoDB services, so neither Docker nor MongoDB is needed.

## Authentication

- **One login for every role**: `POST /api/auth/login {identifier, password, rememberMe}`.
  `identifier` is the user name (`user_auth`) or the e-mail (`users`); both are unique and case-insensitive.
  The role comes from the user's active `user_roles` row.
- **Access token**: JWT (HS256), 15 minutes, with claims `sub`/`userId`, `username`, `role`.
  The client sends it as `Authorization: Bearer <token>`.
- **Refresh token**: a random 256-bit value in an HttpOnly cookie, `Path=/api/auth`.
  Its SHA-256 hash is stored in `user_auth`. It lasts 30 days with "remember me" and
  1 hour without. `POST /api/auth/refresh` replaces it on every use (rotation), and a reused or
  expired token is rejected.
- `POST /api/auth/logout` clears the stored token and the cookie. A password reset also ends the session.
- Only `ACTIVE` users can sign in.
- Roles gate the API: `/api/patient/**` PATIENT, `/api/doctor/**` DOCTOR, `/api/pharmacy/**` PHARMACY,
  `/api/admin/**` and `/api/users/**` ADMIN.

## Endpoints

| Method | Path | Access |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/register/verify`, `/api/auth/register/change-email` | public |
| POST | `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout` | public |
| POST | `/api/auth/password/forgot`, `/password/verify-code`, `/password/reset` | public |
| GET | `/api/auth/me` | signed in |
| GET | `/api/reference-data` (provinces + districts, specialities, departments, hospital roles, allergy / condition types, blood types) | public |
| GET | `/api/hospital/list` (with district, province, latitude, longitude) | public |
| POST | `/api/hospital` `{name, address, provinceId, districtId, phoneNumber, email, latitude, longitude}` | ADMIN |
| GET | `/api/patient/dashboard` | PATIENT |
| GET | `/api/patient/observations` | PATIENT |
| POST | `/api/patient/observations/measurements` `{weight?, height?, measuredAt?}` | PATIENT |
| PUT | `/api/patient/observations/blood-type` `{bloodType}` | PATIENT |
| POST | `/api/patient/observations/entries` `{kind, typeId, name}` | PATIENT |
| DELETE | `/api/patient/observations/entries/{entryId}` | PATIENT |
| GET | `/api/patient/family/search?query=`, `/api/patient/family/list` | PATIENT |
| POST | `/api/patient/family/add` `{patientId, relationship}`, `/api/patient/family/remove` `{patientId}` | PATIENT |
| GET | `/api/users` | ADMIN |
| GET | `/actuator/health` | public |

Errors are always JSON in the form `{"message": "...", "errors": {field: problem}}`.
