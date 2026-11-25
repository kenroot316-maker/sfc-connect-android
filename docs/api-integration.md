# API integration plan

## Known backend shape
The existing school platform uses a NestJS API with the global prefix `/v1`. Previously inspected routes include health readiness/liveness, authentication, user administration, student portal, and parent-child portal routes. These route observations are a starting point only and must be re-verified against the current repository/API contract before implementation.

## Integration rules
1. Confirm the exact request/response DTOs and error envelope from source or an OpenAPI contract.
2. Confirm login, refresh, logout, and password-reset behavior before implementing token lifecycle.
3. Keep access tokens out of logs, analytics, crash reports, and plain preferences.
4. Use HTTPS only; reject cleartext traffic in release builds.
5. Enforce role, campus, guardian-child, and communication permissions on the server.
6. Add bounded timeouts, safe retries for idempotent requests, and user-friendly offline/error states.
7. Never fabricate academic, attendance, finance, or identity data in the UI.

## First integration milestones
- Verify API base URLs and environment ownership.
- Verify authentication lifecycle and current-user response.
- Verify role and campus context.
- Verify student and guardian read-only endpoints.
- Verify messaging policy endpoints before building chat.
- Verify notification registration and delivery contract before enabling FCM.

## Not yet implemented
No production API endpoint, credential, Firebase project, token, or database connection is configured in this repository.
