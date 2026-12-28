# DevConnect API — Lab 01 (Group B)

Completed Spring Boot Lab 01 implementation for **Group B** (starter: `github.com/ayushsharmasst/DevConnectGroupB`).  
Both **Developer** and **Project** modules are implemented end to end using request/response DTOs, service-layer mapping, derived and custom JPQL queries, and PostgreSQL persistence via Spring Data JPA.

## Setup & Database Configuration

1. **Prerequisites**
   - Java 17
   - PostgreSQL running locally (default database: `devconnectb`)

2. **Environment variables (no passwords are committed)**
   `src/main/resources/application.properties` reads database settings from environment variables:
   - `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnectb`)
   - `DB_USERNAME` (default: `devconnect_b`)
   - `DB_PASSWORD` (default: empty — set your local DB password before starting)

   Example startup:
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectb
   export DB_USERNAME=devconnect_b
   export DB_PASSWORD=your_local_password
   ./mvnw spring-boot:run
   ```

3. **Optional seed skills**
   After Hibernate creates the schema on startup, run [`docs/seed-skills.sql`](docs/seed-skills.sql) against PostgreSQL to insert sample skills (`Java`, `Spring Boot`, `PostgreSQL`, `React`, `Docker`) for testing skill assignments and skill-based search.

## API Endpoints

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a developer | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers` | List developers (`page`, `size`, `sort`, `order`) | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill=...` | Case-insensitive skill-based search (`page`, `size`, `sort`, `order`) | `200`, `400` |
| `GET` | `/api/v1/developers/{id}/projects` | List distinct projects owned by or joined by developer | `200`, `404` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List projects (`page`, `size`, `sort`, `order`) | `200` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill=...` | Case-insensitive skill-based search across owner & member skills | `200`, `400` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Equivalent route to list distinct projects for a developer | `200`, `404` |

### Allowed `sort` values
- Developers: `developerId`, `name` (default), `email`, `city`, `yearsOfExperience`, `createdAt`, `updatedAt`
- Projects: `projectId`, `title` (default), `status`, `createdAt`, `updatedAt`
- `order`: `asc` (default) or `desc` (case-insensitive)

## DTO Contracts & Update Semantics

### Developer DTOs
- **`CreateDeveloperRequestDTO`** (`POST`): `name` (req), `email` (req, unique), `password` (req, hashed via `PasswordEncoder`), `phoneNumber` (req, unique), `bio` (req), `city` (opt), `yearsOfExperience` (req), `githubUrl` (opt, unique), `linkedinUrl` (opt, unique), `skillIds` (opt `List<Long>`).
- **`UpdateDeveloperRequestDTO`** (`PUT`): Same profile fields as create **except `password`** (existing password hash is preserved). Replaces all mutable fields; omitted optional fields (`city`, `githubUrl`, `linkedinUrl`) become `null`, and `skillIds: null` or `[]` clears skills.
- **`PatchDeveloperRequestDTO`** (`PATCH`): All fields optional (no `password`). **Omitted fields and explicit `null` values leave the existing value unchanged.** Passing `skillIds: []` clears skills; omitting/`null` preserves existing skills.
- **`DeveloperResponseDTO`**: `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `createdAt`, `updatedAt`. `password` and entity graphs are never exposed.
- **`DeveloperSummaryDTO`**: Bounded summary (`id`, `name`, `email`, `skills`) embedded in `ProjectResponseDTO.owner`.

### Project DTOs
- **`CreateProjectRequestDTO`** (`POST`): `title` (req), `description` (req), `status` (opt `ProjectStatus`, defaults to `OPEN`), `ownerId` (req `Long`), `members` (opt list of `{ developerId, memberRole }`; `memberRole` defaults to `CONTRIBUTOR`).
- **`UpdateProjectRequestDTO`** (`PUT`): `title` (req), `description` (req), `status` (req), `ownerId` (req), `members` (opt; `null` or `[]` clears memberships; retained members preserve `joinedAt`).
- **`PatchProjectRequestDTO`** (`PATCH`): All fields optional. **Omitted fields and explicit `null` values leave existing values unchanged.** Passing `members: []` clears memberships; omitting/`null` preserves existing memberships; providing a list reconciles memberships in place (preserving `joinedAt` for retained members).
- **`ProjectResponseDTO`**: `id`, `title`, `description`, `status`, `owner` (`DeveloperSummaryDTO`), `members` (`List<ProjectMemberSummaryDTO>` with `developerId`, `developerName`, `developerEmail`, `memberRole`, `joinedAt`), `createdAt`, `updatedAt`.

### Enum Values
- `ProjectStatus`: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`
- `MemberRole`: `OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`

### Model-Faithful Relationship Queries
- **Project entity model retained as in Group B starter** (no new `project_skills` table added).
- **Project skill search** uses custom JPQL with `DISTINCT` across `Project.owner.skills` and `Project.members.developer.skills` so projects match whenever the owner or any member has the skill, with zero duplicate rows.
- **Projects by developer ID** uses custom JPQL with `DISTINCT` matching either `p.owner.developerId = :developerId` or `m.developer.developerId = :developerId`.

### Conflict & Error Rules
- `404 Not Found`: unknown developer ID, project ID, or referenced skill/owner/member ID.
- `409 Conflict`: duplicate developer `email`, `phoneNumber`, `githubUrl`, or `linkedinUrl` (excluding self on PUT/PATCH); duplicate project `(title, owner)` (case-insensitive, excluding self on PUT/PATCH); duplicate `developerId` in a project's `members` list.
- `400 Bad Request`: invalid payload, blank `skill` query parameter, or malformed JSON/enum values.

## Key Fixes Made to Starter Code
- Removed hardcoded database password from `application.properties` and wired environment variables.
- Added missing getters/setters on `Project` and `password` getter/setter on `Developer`; fixed unsafe `setSkills` / `addSkills` methods in `Developer` and enabled `orphanRemoval = true` on `Project.members`.
- Added getters and `phoneNumber`/`city` fields to `DeveloperResponseDTO`; added missing `getTotalPages()`/`setTotalPages()` to `PageResponseDTO`.
- Fixed broken empty `@Pattern` regex on `CreateDeveloperRequestDTO.phoneNumber`.
- Fixed `DeveloperRepository` JPQL (`LOWER(s)` → `LOWER(s.name)`), removed invalid `JOIN FETCH` on paginated query (added `countQuery`), and replaced broken native `SELECT COUNT` with derived `existsByEmailOrPhoneNumber`.
- Fixed `DeveloperController` `PATCH` binding (`@PathVariable Long id`, `@RequestBody`), replaced entity request/response types on `PUT`/`PATCH` with DTOs.
- Fixed `GlobalExceptionHandler`: added missing `@ExceptionHandler(MethodArgumentNotValidException.class)` and handlers for `DuplicateResourceException`, `IllegalArgumentException`, `HttpMessageNotReadableException`, and `DataIntegrityViolationException`.

## Postman Collection
Import [`postman/DevConnect_Lab01_GroupB.postman_collection.json`](postman/DevConnect_Lab01_GroupB.postman_collection.json) into Postman to test all endpoints, conflict cases, unknown IDs, skill searches, and developer-project lookups.

## Verification Status & Incomplete Work
- **Verified in this workspace:**
  - Clean Maven compile (`test-compile`) across all 39 main sources and 3 test classes (Java 17).
  - Unit tests passed: **16/16** (`DeveloperServiceImplTest`: 9, `ProjectServiceImplTest`: 7) covering DTO mapping, password hashing, skill resolution, PUT vs PATCH semantics, duplicate conflict checks, missing resource errors, blank skill checks, and member reconciliation.
  - Postman collection JSON validated cleanly.
- **Still to verify locally before submission:**
  - PostgreSQL is not installed in this environment, so live application startup, schema migration, JPQL execution against PostgreSQL, persistence across restarts, and Postman collection requests must be executed locally once PostgreSQL is running with `DB_PASSWORD` set.
- Authentication (`AuthController`, `User`) and pagination enhancements beyond existing `PageResponseDTO` are out of scope for Lab 01 as noted in the handbook.
