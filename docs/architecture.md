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

## Session lifecycle state holder
`SessionViewModel` owns app-wide session state: loading, signed out,
signed in, temporarily unavailable, signing out, and local sign-out failure.
The entry point should call `restoreSession()` once; it asks the repository to
validate a stored token through the API's `/auth/me` endpoint. A 401 is
translated by the repository into a cleared local session and signed-out state.
Network/service errors remain an unavailable state rather than silently
discarding a potentially valid session. Successful sign-in can be handed to
`acceptAuthenticatedUser()`; local sign-out clears the device token only.
This state holder is not yet wired into MainActivity/navigation, and it does
not enable live sign-in or choose an API environment.

## App entry and navigation
`MainActivity` now observes the app-wide session state with lifecycle-aware
Compose collection. It shows a loading state during session restoration,
the signed-out welcome/sign-in flow when no session is configured, the
API-identity-driven role home when signed in, and retryable status screens
for session verification or local sign-out errors. The current composition
root deliberately supplies no repository because no non-production API
environment has been approved; therefore it does not create a network client
or inspect production. The sign-in action remains disabled. Once staging is
approved, replace this unconfigured composition-root binding with the real
Keystore-backed repository and connect the sign-in ViewModel to the form.

## Sign-in form integration
The signed-out sign-in route now observes `SignInViewModel`, submits the
entered email and a temporary password character array, clears the UI password
field after submission, and forwards a successful API identity to
`SessionViewModel`. The successful identity event is consumed once so it
cannot replay after a later local sign-out. The activity's current safe
composition factory deliberately creates the sign-in ViewModel with no
repository and `signInEnabled = false`; this is wiring only and cannot send
credentials to any server.

The sign-in action itself is now disabled unless both an explicit enabled
configuration and a repository are supplied. Password character arrays are
cleared in the ViewModel even if the repository call throws or is cancelled.
