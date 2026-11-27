# Smart Attendance Backend

## Requirements

- Java 21
- PostgreSQL listening on `localhost:${DB_PORT}`, defaulting to port `5432`
- `attendance_db` for the application and `attendance_test` for tests

Set these environment variables before starting the application or running tests:

- `DB_USERNAME`
- `DB_PASSWORD`
- `DB_PORT` (optional; defaults to `5432`)
- `JWT_SECRET` (at least 32 UTF-8 bytes)

No secrets are stored in this project. Hibernate schema management is set to `validate`; Flyway applies migrations from `src/main/resources/db/migration`.

## Endpoints

- `GET /api/health` — public health status
- `POST /api/auth/register` — create a student account and return a bearer token
- `POST /api/auth/login` — authenticate and return a bearer token

Login failures use the same `401` response for an unknown email and an incorrect password.

## Run

From this directory:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```
