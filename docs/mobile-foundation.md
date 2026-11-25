# Mobile foundation milestone

## Implemented in this milestone
- Compose Navigation with welcome and sign-in foundation destinations.
- Centralized SFC brown, warm ivory, and antique-gold theme tokens in the app theme.
- Domain model for an authenticated user with role and permission identifiers supplied by the backend.
- Authentication and school-data repository contracts.

## Deliberately not implemented yet
- No login request is sent and no sample credentials are accepted.
- No role or permission is fabricated on the device.
- No API base URL, production credential, Neon connection, or database access is embedded.
- No student, parent, faculty, or administrator dashboard is exposed before a verified backend session exists.

## Next integration gate
Before implementing the API client, reconcile the mobile authentication contract with the current NestJS API: request/response DTOs, token lifecycle and refresh behavior, logout/revocation behavior, error codes, role/permission payload, and environment-specific API origins. Use a non-production environment for the first live integration test.
