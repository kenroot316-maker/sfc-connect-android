# I-LEARN mobile API integration contract

## Verified source
Inspected `apps/api/src/modules/auth/auth.controller.ts`,
`apps/api/src/modules/auth/jwt-auth.guard.ts`, `apps/api/src/modules/auth/auth.module.ts`,
`apps/api/src/main.ts`, and `packages/shared/src/roles.ts` in the private
`kenroot316-maker/i-learn` repository.

## Authentication routes
API base path: `/v1`.

### Sign in
`POST /v1/auth/login`

Request JSON:
```json
{
  "email": "person@example.edu",
  "password": "provided-by-user"
}
```

The API trims and lowercases email addresses. Passwords are not normalized.
A successful response contains `accessToken` and a nested `user` object with
`id`, `email`, `role`, `campusId`, and `name`.

The API returns one role string for an account, not a roles array or a
permissions array. Preserve the server-provided role identifier; do not invent
additional grants.

### Current session
`GET /v1/auth/me`

Send `Authorization: Bearer <accessToken>`. The response contains
`sub`, `email`, `role`, `campusId`, and `name`.

The guard verifies the JWT, then reloads the account from the database on each
request. Inactive/deleted accounts and tokens invalidated by password, role, or
campus changes are rejected. The app must handle 401 by clearing local session
state and asking the user to sign in again.

## Token lifecycle and limitations
- JWT lifetime is currently 12 hours.
- No refresh-token endpoint was found in the inspected AuthController.
- No logout/revocation endpoint was found in the inspected AuthController.
- Password change is `PATCH /v1/auth/password`; it requires the bearer token,
  `currentPassword`, and `newPassword`. It is not part of sign-in.
- The login rate limiter is process-local/per-warm-instance, not distributed.
- API CORS is configured for browser origins. Native Android calls do not rely
  on browser CORS enforcement.

## Canonical roles
The shared package defines `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`,
`PRINCIPAL`, `DEAN`, `FACULTY`, `STUDENT`, `PARENT`, `ACCOUNTING`,
`FFC`, and `HR_OFFICER`.

The app may use these values to choose presentation after the API returns them.
Every protected request remains subject to backend authorization. A hidden
screen or disabled button is never a security boundary.

## Android implementation status
- Typed Kotlin DTOs now mirror the verified login and current-user payloads.
- A school-branded sign-in form foundation is present. The submit control intentionally remains disabled until a non-production HTTPS API origin and test account are approved.
- Canonical server roles now map to presentation destinations; unknown role strings do not receive an assumed dashboard.
- A Retrofit `AuthApi` interface declares login and current-user calls. The current-user call requires an explicit bearer-token argument.
- A Retrofit client factory now requires an HTTPS base URL with no embedded credentials, query, or fragment. The caller must provide the base URL; none is hard-coded.
- Session tokens are encrypted with AES-GCM using a non-exportable Android Keystore key. Private app preferences contain only the IV and ciphertext. A Keystore key invalidation or corrupt ciphertext clears the local session.
- The authentication repository implements login, current-user lookup, and local sign-out. It never logs credentials or response bodies; 401 on current-user lookup clears the local session. Sign-out is local only because the inspected API has no remote logout endpoint.
- No live API base URL or production request is configured. The app remains disconnected until an approved non-production HTTPS origin and test account are available.
- The repository does not implement token refresh because the inspected API exposes no refresh endpoint.
- A screen-level `SignInViewModel` now exposes immutable loading/error/authenticated-user state through `StateFlow`. It refuses sign-in when the build has not been explicitly configured, clears the supplied password buffer in that case, and delegates enabled sign-in to the repository. The ViewModel is a foundation component and is not yet wired into the screen or given a live API environment.


## Integration safety
- Do not connect to production until a non-production API origin and test
  account are confirmed.
- JWTs are stored only as AES-GCM ciphertext in private app preferences, with the encryption key held by Android Keystore. Do not log tokens, passwords, or sensitive response bodies.
- Do not embed database credentials or call Neon/PostgreSQL directly.
- Do not automatically retry login or password-change requests.
- Until the backend contract changes, handle session expiry around the verified
  12-hour bearer token; do not assume refresh tokens or remote logout exist.

- `SessionViewModel` is now observed by `MainActivity` using lifecycle-aware
  Compose state collection. Session state controls navigation between the
  signed-out flow and the API-identity-driven role home.
- The current composition root intentionally injects no repository while
  the non-production API environment is unapproved. This means the app safely
  starts in signed-out state without making network requests; sign-in remains
  disabled. This is a wiring milestone, not a live authentication test.

- The sign-in form is now wired to `SignInViewModel`; a successful identity
  would be handed to the app session state, and the one-time success event is
  consumed to prevent replay.
- The composition root still supplies a null repository and disables sign-in.
  Entered credentials are not transmitted in this build. A unit test covers
  the missing-repository fallback and password character-array clearing.

- The visible sign-in button is disabled unless a repository and explicit
  enabled configuration are both present. The current build meets neither
  condition. The ViewModel also clears the submitted password array in a
  `finally` block after an attempted repository call.
