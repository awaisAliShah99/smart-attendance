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
- `QR_SECRET` (at least 32 UTF-8 bytes and different from `JWT_SECRET`)
- `ADMIN_EMAIL` and `ADMIN_PASSWORD` only when `app.bootstrap.admin.enabled=true`; the bootstrap password must be at least 12 characters

No secrets are stored in this project. Hibernate schema management is set to `validate`; Flyway applies migrations from `src/main/resources/db/migration`.
Admin bootstrap is disabled by default. When enabled, startup creates an admin only if none exists; it fails rather than modifying an existing non-admin account at `ADMIN_EMAIL`.

## Endpoints

- `GET /api/health` — public health status
- `POST /api/auth/register` — create a student account and return a bearer token
- `POST /api/auth/login` — authenticate and return a bearer token
- `POST /api/admin/users` — admin creates a teacher or admin account
- `POST /api/courses` — teacher creates a course
- `GET /api/courses` — teacher lists owned courses; student lists enrolled courses
- `POST /api/courses/{courseId}/sessions` — owning teacher creates a class session
- `GET /api/courses/{courseId}/sessions` — owning teacher or enrolled student lists sessions
- `GET /api/sessions/{sessionId}/qr` — owning teacher gets a session-bound QR token valid for 30 seconds while the session is active
- `GET /api/sessions/{sessionId}/attendance` — owning teacher lists attendance recorded for a session
- `POST /api/sessions/{sessionId}/attendance` — enrolled student submits the QR token and current coordinates
- `GET /api/courses/{courseId}/report` — owning teacher downloads the course attendance report as CSV
- `POST /api/enrollments` — student enrolls using `{"courseCode":"..."}`; code matching trims surrounding whitespace and ignores case, and duplicate enrollment returns `409`
- `POST /api/courses/{courseId}/enrollments` — student enrolls; duplicate enrollment returns `409`
- `GET /api/courses/{courseId}/students` — owning teacher lists enrolled students

Login failures use the same `401` response for an unknown email and an incorrect password.
Course reports include every enrolled student, including students with no recorded attendance. Since enrollment time is not stored, each student's attendance percentage is calculated against all sessions for the course, including sessions that took place before that student enrolled.

## Run

From this directory:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```
