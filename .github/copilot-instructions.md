# Smart Attendance System

## Stack
- backend/: Spring Boot (latest stable 3.x or newer), Java 21, Maven, PostgreSQL, Flyway, Spring Security + JWT
- mobile/: Flutter (added later)
- docs/: design notes

## Backend architecture
- Layers: controller -> service -> repository. Controllers never touch repositories.
- Package by feature: auth, user, course, session, attendance, report
- Never return JPA entities from controllers, always DTOs
- All schema changes via Flyway migrations (src/main/resources/db/migration). spring.jpa.hibernate.ddl-auto must be validate or none, never update.
- Validate request input (jakarta validation), central @RestControllerAdvice for errors

## Security rules
- Passwords hashed with BCrypt
- JWT secret, DB password and any secrets come from environment variables, never committed
- Roles: STUDENT, TEACHER, ADMIN. Enforce role checks on the server.
- QR token: signed, short-lived (rotates every 30 seconds), tied to one class session, verified on the server
- GPS check: distance computed on the server (Haversine) against the class location and radius, never trusted from the client alone
- A student can mark attendance once per session

## Testing
- Every feature comes with tests (JUnit 5, Spring Boot Test)
- Tests use the separate database attendance_test, never attendance_db
- Run ./mvnw test after every task

## Workflow rules
- One task at a time, change only the files needed
- Do not add dependencies without asking
- Do not change the DB schema without showing the migration first

## Mobile (mobile/)
- Flutter, provider for state, http for API calls, flutter_secure_storage for the JWT, mobile_scanner (scan QR), qr_flutter (show QR), geolocator (GPS)
- Folders: lib/models, lib/api (all HTTP calls in one place), lib/providers, lib/screens, lib/widgets
- Screens never call the API directly, only through providers
- API base URL in one config file, never hardcoded in screens
- The app never decides attendance; the server does all checks. Show server errors as simple messages.
- Never store the JWT in shared_preferences, never log tokens or coordinates
- Ask before adding any package