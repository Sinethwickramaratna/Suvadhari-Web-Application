# Suvadhari backend services

The Suvadhari backend is made of microservices. Each service is a standalone Spring Boot project in
its own folder here, with its own `pom.xml`, `Dockerfile`, `.env` and README.

| Service | Folder | Port | Responsibility |
|---|---|---|---|
| admin_api | [admin_api/](admin_api/) | 5000 (`ADMIN_API_PORT`) | User accounts: registration and e-mail verification, login, access/refresh tokens, password reset, roles, user list. For now it also serves the patient, hospital and reference-data endpoints. |
| family_api | [family_api/](family_api/) | 5001 (`FAMILY_API_PORT`) | Family networks: members, parent/spouse/sibling connections, the derived family tree (grandparents, cousins, in-laws…) and consent-based invitations. Own schema `family` in the `suvadhari` database. |

## Service-to-service calls

Each service owns its data. Services can share the `suvadhari` PostgreSQL database, but each keeps
its tables (and its Flyway history) in its own schema: admin_api uses `public`, family_api uses `family`.
Services never read each other's schemas. When one needs another's data it calls that service's
`/internal/**` endpoints with the shared `X-Internal-Api-Key` header (`INTERNAL_API_KEY` on the
called service). User access tokens are not accepted there, and the public gateway must never route
`/internal/**`.

| Caller | Called | Endpoint | Purpose |
|---|---|---|---|
| family_api | admin_api | `POST /internal/directory/users/lookup`, `GET /internal/directory/patients/{patientId}` | Names, gender and patient ID of patients (nothing else) |
| (clinical services, future) | family_api | `GET /internal/family/users/{userId}/biological-relatives` | Registered biological relatives, for consent-gated family-history checks |

## Adding a service

1. Create `Backend/<service_name>/` as its own Spring Boot project, with base package `com.suvadhari.<servicename>`.
2. Give it its own port variable (`<SERVICE_NAME>_PORT`) and its own `.env` / `.env.example`.
3. Accept the access tokens issued by admin_api: configure a resource server with the same
   `JWT_SECRET` and issuer `suvadhari` (see `admin_api/.../security/JwtConfig.java`). Tokens carry
   `sub`/`userId`, `username` and `role`, so the service does not need to call admin_api on every request.
4. Add it to `Web/docker-compose.yml` and to the table above.

The client calls `VITE_API_BASE_URL` (`http://localhost:5000/api`, admin_api) and
`VITE_FAMILY_API_BASE_URL` (`http://localhost:5001/api`, family_api). When a gateway or reverse proxy
is added, route by path prefix (`/api/family-*` to family_api, the rest to admin_api) and point both
variables at it.

## Run

- One service: `cd admin_api && mvn spring-boot:run` (or `cd family_api && mvn spring-boot:run`)
- Everything with Docker: `docker compose up --build` from `Web/`
