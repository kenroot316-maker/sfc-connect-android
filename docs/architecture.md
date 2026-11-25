# Architecture baseline

## System boundary
SFC Connect is a client of the existing I-LEARN platform. The backend remains the authority for identity, roles, campus scope, academic records, parent-child relationships, communication policy, and audit events.

Android -> HTTPS API -> existing NestJS service -> existing PostgreSQL/Neon database.

The mobile application must not:
- Connect directly to Neon/PostgreSQL.
- Embed database URLs, service-role keys, or backend secrets.
- Treat hidden UI elements as authorization.
- Store sensitive academic or financial records in an unprotected cache.

## Android layers
- Presentation: Jetpack Compose screens and state holders.
- Domain: use cases and app-facing models, independent of transport DTOs.
- Data: repositories, API clients, DTO mapping, and carefully scoped local cache.
- Platform: secure token storage, notifications, connectivity, and background work.

## Role model
The app may present role-specific navigation for Student, Teacher/Faculty, Parent/Guardian, Administrator, and Superadmin. The backend must independently authorize every request. A user with multiple roles must receive only the permissions granted by the backend.

## Visual identity
Use a restrained school palette: deep brown, warm ivory, and antique gold. Use the official school crest only from a verified school-provided asset, preserving its original proportions and colors.

## Environment separation
Development, staging, and production API origins must be distinct configuration values. Production must never be the implicit target for local development. Do not add production credentials to the repository.

## Authenticated home shell
The Android UI includes a role-aware home shell that accepts only an API-resolved
`AuthenticatedUser`. It displays the returned identity and role, and routes
unknown role strings to an access-review state rather than granting a default
dashboard. The shell is presentation only: no feature permissions or school
records are fabricated, and every future feature must use backend-authorized
API responses. The shell is not yet connected to a live session because the
mobile API environment has not been approved.
