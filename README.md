# Employee Directory

A small full-stack app to view, search, add, edit and deactivate employee records.

- **Backend:** Java 17, Spring Boot 3, Spring Data JPA, Bean Validation, Flyway
- **Database:** PostgreSQL 16 (H2 in PostgreSQL mode for tests)
- **Frontend:** React 18 + TypeScript, built with Vite, served by nginx
- **Runtime:** Docker Compose

![Employee list](docs/screenshots/01-list.png)

| Validation and duplicate errors | Deactivation needs confirmation | Concurrent edit detected |
|---|---|---|
| ![Form errors](docs/screenshots/02-form-errors.png) | ![Deactivate confirmation](docs/screenshots/03-deactivate-confirm.png) | ![Concurrent edit](docs/screenshots/04-concurrent-edit.png) |

## Run it

Requires Docker with Compose v2.

```bash
docker compose up --build
```

| What | URL |
|---|---|
| App | http://localhost:3000 |
| API | http://localhost:8080/api/employees |
| API docs (Swagger UI) | http://localhost:8080/swagger-ui.html |

The first build takes a few minutes (it downloads dependencies and **runs the backend test
suite as part of the image build**, so a failing test stops the build). The database is
created and seeded automatically on first start.

To reset the database to the seed data:

```bash
docker compose down -v && docker compose up --build
```

### Running without Docker

Backend (needs Java 17, Maven and a PostgreSQL database; connection settings come from
`DB_URL`, `DB_USERNAME` and `DB_PASSWORD`):

```bash
cd backend
mvn test            # tests only, uses in-memory H2, no database needed
mvn spring-boot:run
```

Frontend (needs Node 18+; `/api` is proxied to `localhost:8080`):

```bash
cd frontend
npm install
npm run dev         # http://localhost:5173
```

## Features

| Requirement | Where |
|---|---|
| List with ID, full name, email, department, status | `EmployeeTable.tsx`, `GET /api/employees` |
| Search by name or email | Case-insensitive, matches first, last or full name and email; debounced in the UI |
| Department filter | `?department=`; plus a status filter (`?status=`) |
| Empty state | Different messages for "no matches" (with Clear filters) and "no employees yet" |
| Add and edit | One form (`EmployeeForm.tsx`) in a dialog |
| Unique employee ID and email | Checked in the service, enforced again by database unique constraints |
| Validation messages | Shown under each field; server errors are mapped onto the same fields |
| Deactivate, never delete | `PATCH /api/employees/{id}/deactivate` sets `status = INACTIVE` |
| Confirmation before deactivating | `ConfirmDeactivate.tsx` |
| Active / Inactive clearly different | Coloured badge with a dot and text; inactive rows are greyed |
| Loading feedback | Spinner on first load, dimmed table while refreshing, spinners on Save / Deactivate |
| Success and error feedback | Toast notifications, plus inline errors in the form |
| Seed data | 10 employees, 4 departments, 2 inactive (`V2__seed_employees.sql`) |
| Tests | 30 API tests in `EmployeeApiTest.java` |
| Two people editing the same employee | Optimistic locking: the second save is rejected with a "Load latest details" option instead of silently overwriting |

## API

All endpoints are under `/api`.

| Method | Path | Description | Success |
|---|---|---|---|
| GET | `/employees?search=&department=&status=` | List, all filters optional, sorted by employee ID | 200 |
| GET | `/employees/{id}` | One employee | 200 |
| POST | `/employees` | Create | 201 + `Location` header |
| PUT | `/employees/{id}` | Update (full replacement of the editable fields; must include the `version` that was loaded) | 200 |
| PATCH | `/employees/{id}/deactivate` | Set status to INACTIVE | 200 |
| GET | `/departments` | Allowed department names | 200 |

Request body for create and update:

```json
{
  "employeeId": "EMP011",
  "firstName": "Neha",
  "lastName": "Kapoor",
  "email": "neha.kapoor@example.com",
  "department": "Marketing",
  "dateOfJoining": "2025-10-01",
  "status": "ACTIVE",
  "version": 0
}
```

`version` comes from the GET/list response. It is ignored on create and required on update.
Every response includes the current `version`.

Every error uses the same shape, so the frontend has one thing to handle:

```json
{
  "status": 409,
  "error": "Conflict",
  "code": "DUPLICATE_VALUE",
  "message": "Some values are already in use",
  "fieldErrors": { "email": "Email neha.kapoor@example.com is already in use" },
  "timestamp": "2026-12-12T10:15:30Z"
}
```

| Status | When |
|---|---|
| 400 | Missing or invalid fields, unknown department, impossible date, unknown status, malformed JSON |
| 404 | Employee ID in the path doesn't exist, or unknown URL |
| 405 | Unsupported method, for example `DELETE` (records are never deleted) |
| 409 `DUPLICATE_VALUE` | Employee ID or email already used by another employee |
| 409 `STALE_VERSION` | Someone else saved this employee after you loaded it |

Try it:

```bash
curl "http://localhost:8080/api/employees?search=sharma"
curl -X POST http://localhost:8080/api/employees -H 'Content-Type: application/json' \
  -d '{"employeeId":"EMP011","firstName":"Neha","lastName":"Kapoor","email":"neha@example.com","department":"Marketing","dateOfJoining":"2025-10-01","status":"ACTIVE"}'
curl -X PATCH http://localhost:8080/api/employees/1/deactivate
```

## Project structure

```
backend/
  src/main/java/com/example/directory/
    employee/   Employee entity, request/response records, repository,
                specifications (search filters), service (business rules), controller
    common/     ApiError, custom exceptions, GlobalExceptionHandler
  src/main/resources/db/migration/   V1 schema, V2 seed data, V3 version column (Flyway)
  src/test/java/.../EmployeeApiTest.java
frontend/
  src/api/client.ts        typed fetch wrapper, ApiError with field errors
  src/validation.ts        client-side checks that mirror the backend
  src/components/          table, form, confirm dialog, modal, badge, toasts
  src/App.tsx              state, filters, data loading
  nginx.conf               serves the app and proxies /api to the backend
docker-compose.yml
docs/screenshots/
```

## Design decisions

**Layering.** Controller (HTTP only) → service (business rules: normalisation, department
check, uniqueness) → repository. The controller never touches the entity; it works with
`EmployeeRequest` and `EmployeeResponse` records, so the API shape and the table can change
independently.

**Uniqueness is checked twice, on purpose.** The service checks both employee ID and email
before saving, which lets it report both clashes at once with friendly messages. That check
alone has a race: two requests can pass it at the same moment. The database's unique
constraints close that gap, and `GlobalExceptionHandler` turns the resulting
`DataIntegrityViolationException` into the same 409 response. A test proves the constraint
holds even when the service check is bypassed.

**Case-insensitive uniqueness through normalisation.** Employee IDs are trimmed and
upper-cased, emails trimmed and lower-cased, before saving. So `emp001` clashes with
`EMP001` and `A@x.com` with `a@x.com`, using plain unique constraints that work the same on
PostgreSQL and H2.

**Soft delete.** Deactivation only changes `status`. Records are never deleted, so history
is kept and an employee can be reactivated by editing their status. Deactivating an
already-inactive employee returns 200 (idempotent) instead of an error.

**Optimistic locking for concurrent edits.** Each row has a `version` column that Hibernate
increments on every update (`@Version`). The client sends back the version it loaded; if it
no longer matches, the service rejects the save with `409 STALE_VERSION` and the form offers
"Load latest details". If two saves race at the exact same moment, Hibernate's versioned
`UPDATE ... WHERE version = ?` catches it and the same 409 is returned. This avoids the
"last write wins" problem without locking rows while someone has a form open.

**Search uses JPA Specifications.** Each filter is optional and adds its condition only when
present. User input is escaped so `%` and `_` are treated as text, not wildcards.

**Flyway owns the schema.** Hibernate runs with `ddl-auto=validate`: it checks that the
entity matches the tables but never changes them. Tests run the same migrations on H2.

**Frontend.** Plain React state, no state library, since there is one screen. The search box
is debounced (300 ms), and each list request cancels the previous one with an
`AbortController`, so a slow old response can never overwrite newer results. Validation runs
in the browser for instant feedback, but the backend is the authority; any server error is
shown next to the matching field.

**API documentation.** springdoc generates an OpenAPI spec from the controllers; Swagger UI at
`/swagger-ui.html` lets you try every endpoint from the browser.

**Docker.** Multi-stage images keep runtime images small (JRE only for the backend, nginx
for the frontend). nginx proxies `/api`, so the browser only talks to one origin and no
CORS setup is needed. The database port is not published to the host.

## Assumptions

- **Departments are a fixed list** (Engineering, Finance, Human Resources, Marketing,
  Operations, Sales), served by `GET /api/departments` and validated on the server. This
  keeps the filter clean. In a larger system they would be their own table.
- **Date of joining may be in the future**, since people are often added before they start.
- **Employee ID format:** 3-20 letters, digits or hyphens, stored in upper case (for
  example `EMP011`).
- **No authentication**, since the brief didn't ask for it. Anyone who can reach the app can
  edit records.
- **No pagination.** The list returns all matching rows, which is fine at this size. For
  thousands of employees I'd add `page`/`size` parameters with Spring Data `Pageable`.
- **Deactivated employees stay in the list** (greyed out) so they can still be found and
  reactivated. Use the status filter to hide them.

## Possible next steps

Pagination and sorting by column, an audit log of who changed what, authentication with
roles (for example only HR can deactivate), frontend tests with Vitest and React Testing
Library, and Testcontainers to run the backend tests against real PostgreSQL in CI.
