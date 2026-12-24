# Volunteer Shift Hub (Spring Boot — Lab 02)

A Spring Boot REST API providing the persisted foundation for **Volunteer Shift Hub**: a directory of community **organizer profiles** and the **volunteer shift listings** they own.

## Scope

### Included in Lab 02
- Two persisted modules under base package `edu.sst.volunteershifthub`:
  - `OrganizerProfile` (`edu.sst.volunteershifthub.entity.OrganizerProfile`)
  - `VolunteerShift` (`edu.sst.volunteershifthub.entity.VolunteerShift`)
- Full controller -> service -> repository -> entity layering with separate DTOs for create, replace, patch, and response payloads.
- Relational database persistence (file-backed H2) so records survive application restarts.
- Case-insensitive unique contact email enforcement on `OrganizerProfile` (`409 Conflict`).
- Case-insensitive exact tag search with distinct results using bound JPQL parameters.
- Owner existence check before listing shifts for an owner (`404 Not Found` for unknown owners).

### Intentionally Deferred to Later Labs
- Event publishing, shift capacity enforcement, volunteer sign-ups, and cancellations
- Authentication/JWT, pagination, and a global `@RestControllerAdvice` error handler

## Tech Stack
- Java 17 (compatible with JDK 17–25; verified on JDK 25 with `release 17`)
- Spring Boot `4.2.1` (`webmvc`, `data-jpa`, `validation`)
- Hibernate ORM / Spring Data JPA
- H2 Database (file-backed for persistence across restarts; in-memory for unit/MockMvc tests)
- Maven Wrapper (`./mvnw` / `mvnw.cmd`)

## Setup and Running

### Prerequisites
- JDK 17 or newer installed and available on `PATH` / `JAVA_HOME`.

### Run the Application
```powershell
# Windows PowerShell
.\mvnw.cmd spring-boot:run
```
```bash
# macOS / Linux
./mvnw spring-boot:run
```
The server starts on `http://localhost:8080`.

### Run the Tests
```powershell
# Windows PowerShell
.\mvnw.cmd test
```
```bash
# macOS / Linux
./mvnw test
```
> **Note (JDK 25 / restricted environments):** If Mockito self-attach prints a warning or hangs in a restricted environment, pass Mockito as a Java agent:
> ```powershell
> .\mvnw.cmd "-DargLine=-javaagent:$env:USERPROFILE\.m2\repository\org\mockito\mockito-core\5.24.0\mockito-core-5.24.0.jar" test
> ```

## Database Configuration

By default, `src/main/resources/application.properties` uses a **file-backed H2 relational database** so records persist across restarts with zero external database setup:

```properties
spring.application.name=Volunteer Shift Hub
spring.datasource.url=jdbc:h2:file:./data/volunteershifthub;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
server.error.include-message=always
```

- Database files are written to `./data/volunteershifthub.mv.db` (ignored by `.gitignore`).
- Tests use an isolated in-memory H2 database configured in `src/test/resources/application.properties`.
- `PersistenceRestartTests` separately boots two sequential embedded Tomcat instances against the same temporary H2 file to verify restart durability end-to-end.

### Optional: Switching to PostgreSQL or MySQL
To use an external relational database instead of H2, add its JDBC driver to `pom.xml` and update `spring.datasource.*` in `src/main/resources/application.properties`:
```properties
# Example PostgreSQL configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/volunteershifthub
spring.datasource.username=postgres
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
```

## Domain Model & Repositories

### Entities (`edu.sst.volunteershifthub.entity`)
- **`OrganizerProfile`** (table: `organizer_profiles`):
  - `id` (`Long`, generated identity PK)
  - `name` (`String`, required, max 200)
  - `email` (`String`, required, unique, max 255)
  - `mission` (`String`, required, max 1000)
  - `causes` (`Set<String>`, `@ElementCollection` in `organizer_profile_causes`)
  - `shifts` (`List<VolunteerShift>`, `@OneToMany(mappedBy = "owner")`)
- **`VolunteerShift`** (table: `volunteer_shifts`):
  - `id` (`Long`, generated identity PK)
  - `title` (`String`, required, max 200)
  - `description` (`String`, required, max 2000 — includes assignment and meeting details)
  - `causeTags` (`Set<String>`, `@ElementCollection` in `volunteer_shift_tags`)
  - `owner` (`OrganizerProfile`, `@ManyToOne(optional = false)` FK column `owner_id`)

### Repositories (`edu.sst.volunteershifthub.repository`)
- **`OrganizerProfileRepository`**:
  - `findByEmailIgnoreCase(String email)` — case-insensitive uniqueness check
  - `findDistinctByTag(@Param("tag") String tag)` — JPQL:
    ```sql
    SELECT DISTINCT p FROM OrganizerProfile p JOIN p.causes c WHERE LOWER(c) = LOWER(:tag)
    ```
- **`VolunteerShiftRepository`**:
  - `findDistinctByTag(@Param("tag") String tag)` — JPQL:
    ```sql
    SELECT DISTINCT s FROM VolunteerShift s JOIN s.causeTags t WHERE LOWER(t) = LOWER(:tag)
    ```
  - `findByOwner_Id(Long ownerId)` — invoked after verifying `organizerProfileRepository.existsById(ownerId)`

## DTO Decisions & Update Rules

Separate DTO classes live in `edu.sst.volunteershifthub.dto`. Entities never leave the service/persistence layers.

| Resource | Create DTO | Replace DTO (PUT) | Patch DTO (PATCH) | Response DTO |
| --- | --- | --- | --- | --- |
| `OrganizerProfile` | `OrganizerProfileCreateRequest` | `OrganizerProfileReplaceRequest` | `OrganizerProfilePatchRequest` | `OrganizerProfileResponse` |
| `VolunteerShift` | `VolunteerShiftCreateRequest` | `VolunteerShiftReplaceRequest` | `VolunteerShiftPatchRequest` | `VolunteerShiftResponse` |

### Fields
- **`OrganizerProfile` Request DTOs**: `name`, `email`, `mission`, `causes` (`List<String>`)
- **`OrganizerProfileResponse`**: `id`, `name`, `email`, `mission`, `causes`
- **`VolunteerShift` Request DTOs**: `title`, `description`, `causeTags` (`List<String>`), `ownerId` (`Long`)
- **`VolunteerShiftResponse`**: `id`, `title`, `description`, `causeTags`, `ownerId`

### PUT vs PATCH & Explicit `null` Handling
- **`PUT` (Replace)**: Supplies the full editable state. All fields are required and validated via Bean Validation (`@Valid`). The generated `id` is always preserved. Updating a profile while keeping its own email (even with changed casing) succeeds (`200 OK`); switching to another profile's email returns `409 Conflict`.
- **`PATCH` (Partial Update)**: Implemented as POJOs with internal boolean presence flags (`nameProvided`, `emailProvided`, `missionProvided`, `causesProvided`; `titleProvided`, `descriptionProvided`, `causeTagsProvided`, `ownerIdProvided`) set inside each setter and annotated with `@JsonIgnore` on their getters.
  - **Omitted field**: Setter is never called -> existing database value is **preserved**.
  - **Explicit `null` (e.g., `{"mission": null}` or `{"ownerId": null}`)**: Setter **is** called with `null`, so the presence flag is `true` while the value is `null` -> rejected with **`400 Bad Request`** because all fields on both resources are required and cannot be cleared to `null`.
  - **Empty JSON body `{}`**: No presence flags set -> existing record is preserved (`200 OK`).
  - **Blank text, invalid email (including dotless domains like `user@domain`), empty tag list, blank tag entry, or non-positive `ownerId`**: Rejected with **`400 Bad Request`**.
  - **Duplicate email or unknown `ownerId` on PATCH**: Rejected with **`409 Conflict`** / **`404 Not Found`**.
- **Tag Normalization**: Tags are trimmed and deduplicated case-insensitively (preserving first-seen casing and insertion order).

## API Endpoints

### Organizer Profiles (`/api/profiles`)
| HTTP | Path | Controller Method | Success | Common Errors |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` | `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | — |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` | `400` |

### Volunteer Shifts (`/api/listings`)
| HTTP | Path | Controller Method | Success | Common Errors |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` | `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200 OK` | — |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | `400`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` | `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | `400`, `404` |

Empty lists or searches with no matches return `200 OK` with `[]`.

## Sample Walkthrough (`curl` Examples)

### 1. Create Organizer Profile (`201 Created`)
```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Organizes riverside cleanups",
    "causes": ["environment"]
  }'
```

### 2. Create Volunteer Shift (`201 Created`)
```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Riverside sorting shift",
    "description": "Saturday 09:00 at the east entrance",
    "causeTags": ["cleanup"],
    "ownerId": 1
  }'
```

### 3. Search Both by Tag (Mixed-Case Exact Match, `200 OK`)
```bash
curl -i "http://localhost:8080/api/profiles/search?tag=EnViRoNmEnT"
curl -i "http://localhost:8080/api/listings/search?tag=CLEANUP"
```

### 4. Retrieve Listings Through Owner (`200 OK`, or `404` if Owner Unknown)
```bash
curl -i http://localhost:8080/api/listings/by-owner/1
curl -i http://localhost:8080/api/listings/by-owner/99999
```

### 5. Partial Update (`PATCH`) — Preserves Other Fields (`200 OK`)
```bash
curl -i -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{"description": "Saturday 09:00 at the east entrance (gloves provided)"}'
```

### 6. Explicit `null` on `PATCH` (`400 Bad Request`)
```bash
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"mission": null}'
```

### 7. Full Replace (`PUT`, `200 OK`)
```bash
curl -i -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Expanded riverside cleanups and education",
    "causes": ["environment", "education"]
  }'
```

### 8. Duplicate Contact Email (`409 Conflict`)
```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Duplicate Org",
    "email": "RIVER-TEAM@example.test",
    "mission": "Tests case-insensitive email uniqueness",
    "causes": ["environment"]
  }'
```

## Postman Collection

Import [`postman/Volunteer_Shift_Hub_Lab02.postman_collection.json`](postman/Volunteer_Shift_Hub_Lab02.postman_collection.json) into Postman. It includes:
- Collection variables (`baseUrl`, `ownerId`, `shiftId`) automatically populated by the create requests
- All 13 API endpoints covering the `River Cleanup Collective` / `Riverside sorting shift` walkthrough
- Mixed-case and no-match tag searches, owner lookups (existing & unknown), `PUT`, `PATCH` (single field & explicit `null`), duplicate email (`409`), missing IDs (`404`), and invalid input (`400`)

## Verification Results

All automated integration and restart-persistence tests pass:

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
- VolunteerShiftHubApplicationTests (5 tests):
  - sampleWalkthroughEndToEnd: PASS
    (empty lists -> create profile/shift 201 -> GET DTO fields -> mixed-case tag search -> partial tag returns [] -> owner lookup)
  - profileReplacePatchAndExplicitNullHandling: PASS
    (PUT full replace & same-email case update -> PATCH single field preserves rest -> explicit null returns 400 -> empty {} returns 200)
  - shiftReplacePatchAndExplicitNullHandling: PASS
    (PUT reassigns owner -> PATCH title preserves rest -> explicit null returns 400 -> owner with 0 shifts returns [])
  - duplicateEmailAndMissingRecordsAndInvalidInputs: PASS
    (case-insensitive duplicate email 409 on POST/PUT/PATCH -> missing profile/shift/owner 404 -> invalid inputs & blank/missing tag 400)
  - tagSearchReturnsDistinctRecordsEvenWithMixedCaseDuplicateTags: PASS
    (JPQL DISTINCT returns matching record once)
- PersistenceRestartTests (1 test):
  - recordsSurviveFullApplicationRestart: PASS
    (Boot #1 embedded Tomcat on file-backed H2 -> POST/PATCH via HTTP -> full context close -> Boot #2 on same H2 file -> GET, mixed-case search, owner lookup, 409 conflict, 404 unknown owner)
BUILD SUCCESS (14.450 s)
```
