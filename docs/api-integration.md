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
- The QA and Live variants now provide separate explicit API origins. Live authentication uses the production school API; QA uses isolated QA. Production login and transactional mobile workflows still require real-account/device verification.
- The repository does not implement token refresh because the inspected API exposes no refresh endpoint.
- A screen-level `SignInViewModel` exposes immutable loading/error/authenticated-user state through `StateFlow`. It refuses sign-in unless both a repository and explicit enabled configuration are supplied, clears the submitted password buffer, and delegates enabled sign-in to the repository. The sign-in form is wired to this ViewModel, but the composition root still injects no repository and explicitly disables sign-in.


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


## Current verification status
GitHub Actions has repeatedly reported the Android CI job as failed before returning any step summaries. The latest inspected job had no step list, and its check-run output contained no diagnostic text. This does not establish whether the failure is due to runner provisioning, workflow setup, repository configuration, or source code. Do not treat the project as build-verified until a complete CI run succeeds or a local Android build is recorded.

## Current app entry behavior
- The welcome and sign-in screens use the school brown, ivory, and antique-gold visual palette.
- The signed-in home shell displays identity fields returned by the API and selects a presentation space from the canonical role string.
- Unknown role values go to an access-review state; client-side role mapping is presentation only and grants no permissions.
- Academic, messaging, voting, parent, and administrative modules are not yet connected to live data. They must be integrated against documented backend endpoints and server-side authorization rules rather than mocked as real school records.

## Verified communication API contracts

The following routes were inspected in the I-LEARN API controllers and service
implementations. They are declared in the Android CommunicationApi; they are
not yet connected to a live repository or screen.

| Method | Route | Mobile use | Backend boundary |
|---|---|---|---|
| GET | /v1/notifications | Current user's inbox; limit, offset, optional unreadOnly=true | JWT subject scopes rows to the caller |
| GET | /v1/notifications/unread-count | Bell badge count | Current user's unread rows only |
| POST | /v1/notifications/:id/read | Acknowledge one inbox item | Foreign/unknown IDs quietly affect zero rows |
| POST | /v1/notifications/read-all | Mark caller's inbox read | Current user's unread rows only |
| GET | /v1/announcements | Campus/network announcements visible to the caller | Audience is filtered against the JWT role |

All calls require a bearer token. Campus-scoped routes also require the
x-tenant-id campus context used by the API tenant middleware. The Android API
declarations require that campus ID explicitly; they do not infer a campus or
select one on behalf of the user. An account without a campus context must not
call campus-only endpoints until the backend contract defines its correct scope.

The notification list response is { items, total, unreadCount }; each item
contains id, campusId, userId, type, title, body, link, readAt, createdAt.
The unread-count response is a number. Read acknowledgements return { marked }.
Announcement reads return an array with id, title, body, audience, pinned,
publishedAt, authorName, and scope.

The Android client now has DTO/domain mappings and a repository boundary for
these contracts, with mapping tests committed. It deliberately has no live
base URL, token injection, or production network access. Before implementation
is enabled, add repository integration tests against an approved staging
environment and confirm tenant header behavior for each account class.

## Verified academic API surface (read-only discovery)

The inspected AcademicController exposes:
- GET /v1/academic/overview (optional date=YYYY-MM-DD) for campus counts,
  active academic year/term, level breakdown, and attendance summary.
- GET /v1/academic/years.
- GET /v1/academic/sections with optional academic-year, level-type, and grade-level filters.
- GET /v1/academic/subjects with optional level-type, grade-level, and search query.
- GET /v1/academic/faculty.
- GET /v1/academic/loads with optional term, section, faculty, level, mine, and today filters.

The controller's read-role allowlist is SUPER_ADMIN, CAMPUS_ADMIN, REGISTRAR,
PRINCIPAL, DEAN, and FACULTY. Academic setup writes are restricted to
SUPER_ADMIN, CAMPUS_ADMIN, and REGISTRAR. These role declarations are backend
policy, not a client-side authorization rule. The mobile app should begin with
read-only integration and must not expose academic setup writes without a
separate product decision and server-confirmed authorization.

The academic service executes reads inside the campus tenant scope. The
overview is a registrar-oriented campus aggregate and should not automatically
be shown to students or parents. Learner-specific academic endpoints and their
privacy/guardian relationship rules need a separate endpoint-by-endpoint
review before mobile exposure.
## Mobile communication feature status

The Android app now includes:
- CommunicationApi declarations for the verified notification and announcement read routes.
- DTO/domain mappings and a repository implementation that reuses the encrypted access token.
- Explicit campus context for personal notification inbox operations. The repository refuses inbox calls when the authenticated account has no campus ID rather than guessing one.
- Announcement reads that can omit campus context for network-wide accounts, matching the backend RLS behavior.
- A role-home entry, Compose inbox/announcement feed, refresh action, mark-one-read, and mark-all-read flows.

These pieces are implemented but intentionally not activated against a server: MainActivity currently supplies a null repository, so the screen reports that secure API setup is pending. This is not a live integration test and does not mean announcements or notifications have been fetched. Before activation, create a repository using an approved HTTPS staging origin, the same KeystoreTokenStore used by AuthRepositoryImpl, and the campusId from the authenticated session. Keep campusId null for network-wide accounts; never fabricate it.

UI and repository wiring should be validated by Android CI before this feature is considered build-ready. No push notification registration, real-time chat, background polling, or production API access has been added.
The communication ViewModel also clears its in-memory inbox and announcement
state when the authenticated user changes or signs out. This prevents one
account's previously displayed school content from remaining visible after an
account switch. A small unit test verifies that an unconfigured repository
does not fabricate inbox rows or unread counts.

## Android academic transport declarations

The Android project now declares typed, read-only Retrofit contracts and
response DTOs for the verified academic routes: years, sections, subjects,
faculty, and loads. These declarations preserve the server response shapes,
including the years wrapper, the loads wrapper, optional adviser/faculty
summaries, and schedule entries.

The academic controller currently allows only SUPER_ADMIN, CAMPUS_ADMIN,
REGISTRAR, PRINCIPAL, DEAN, and FACULTY for these routes. Although the API
declarations exist, no academic repository, screen, or live request is wired
into the app yet. The composition root remains disconnected and sign-in
disabled. The app must not call these routes for STUDENT or PARENT accounts,
and must not expose the campus-wide overview as a learner dashboard. Student
grades, attendance, schedules, and parent-child access require separate
verified endpoints and server-side relationship checks.

The announcement Retrofit header is nullable so a network-wide account can
omit x-tenant-id when the backend allows it. Campus-only notification actions
still require an explicit campus ID.


## Android academic repository status (current)

The read-only academic repository and domain models are now implemented for
academic years, sections, subjects, faculty, and loads. The repository reuses
the encrypted Keystore token, requires an explicit campus ID, normalizes empty
optional filters to omitted query parameters, and maps the verified API
responses into domain models. It also applies a conservative client-side
read-role guard matching the controller's current allowlist; backend JWT/RBAC
and tenant enforcement remain authoritative.

The role guard has a unit test covering all six allowed roles and rejecting
student, parent, finance, HR, unknown, and incorrectly cased role values.
This repository is not yet injected into the app, and no academic screen or
live academic request is active. The app remains disconnected from production.


## Academic catalogue presentation

A brown/ivory read-only academic catalogue screen now presents academic
years, sections, subjects, faculty, and class loads. Its entry point is shown
only for the six role identifiers currently permitted by the inspected
AcademicController. Student and parent accounts do not receive this entry.
The screen is backed by an AcademicViewModel and repository interface, but
the composition currently supplies no academic repository. It therefore
shows an explicit secure-connection-pending state and never invents school
records. The screen and view model are presentation scaffolding, not a
live academic integration. In-memory state is cleared when the account
identity changes.

## Faculty workspace (implemented, not connected)

- Added a faculty-only workspace entry for the canonical `FACULTY` role.
- The workspace is designed to request only `GET /v1/academic/loads?mine=true`. The existing I-LEARN service resolves `mine=true` to the authenticated JWT subject (`caller.sub`), rather than trusting a faculty ID supplied by the client.
- The screen presents assigned subject, section, and weekly schedule entries. It does not use the registrar overview or request the campus-wide faculty load list.
- The view model rejects non-faculty roles and does not invent assignments when no repository is configured.
- The app currently constructs this view model with `repository = null`; therefore no API request is sent and the screen remains in a clearly identified connection-pending state. An approved non-production API and test faculty account are still required before integration testing.
- Added unit tests for the unconfigured state and exact role gating. Build/test execution remains unverified because the GitHub Actions runner has not been providing job-step logs.

## Verified student self-service portal API

The I-LEARN `PortalController` exposes these routes for the canonical `STUDENT` role:
- `GET /v1/portal/me` — identity and current enrollment profile.
- `GET /v1/portal/me/schedule` — current enrollment's section schedule and assigned subject/faculty rows.
- `GET /v1/portal/me/grades` — the caller's grade terms, subject components, finals, and GWA.
- `GET /v1/portal/me/attendance` — the caller's attendance summary and recent records.

The controller resolves the Student record using `Student.userId = JWT sub`; clients do not submit a student ID. Every route runs inside campus tenant context and the server's STUDENT role guard. The mobile client must supply the authenticated campus ID as `x-tenant-id` and the bearer token.

The Android app now contains typed Retrofit contracts, DTO/domain mappings, a student-only repository guard, a learning-hub screen, and view-model tests for non-student denial and safe unconfigured state. The screen is integrated into the STUDENT role home. It is not yet connected: the composition root deliberately supplies no student repository, so no network calls occur. Do not confuse the implementation contract with a live data test.

Do not use registrar endpoints such as `/v1/enrollment/students/:id` or administrative SF9/SF10 report endpoints for student self-service. Those endpoints accept record identifiers and are not authorized for STUDENT in the inspected controller. Use only the four `/portal/me` routes above for the signed-in learner.

The student portal currently also exposes `/portal/me/finance` and `/portal/me/faith`; these are intentionally not included in this learning-hub release. Faith is feature-gated, and financial records/payment actions require separate product, privacy, and safety review before mobile presentation.



## Verified parent/guardian portal API

The I-LEARN `PortalController` exposes two parent-only read routes:
- `GET /v1/portal/children` — returns the signed-in guardian's linked children, relationship, current enrollment summary, attendance rate, latest GWA, and finance summary.
- `GET /v1/portal/children/:id` — returns a linked child's profile, grades, attendance, and finance detail. Before building the detail payload, the controller explicitly queries `GuardianStudent` using the guardian ID resolved from `Guardian.userId = JWT sub` and the requested student ID. If the link is absent, it returns not found.

Both routes require the canonical PARENT role and campus tenant context. The client does not resolve guardian identity or decide which children belong to an account. Child detail requests carry an ID only as a lookup key; the backend verifies the guardian-child relationship before returning any data. The API uses the same campus-scoped tenant transaction as the student portal.

The Android project now contains typed parent Retrofit declarations, DTO/domain mappings, a PARENT-only repository, a family workspace view model and screen, and unit tests for the safe unconfigured state and role rejection. The workspace presents linked-child summaries and read-only detail for attendance, grades, and finance. Mock payment creation/confirmation routes are intentionally not included; no financial transaction can be initiated from this mobile workspace.

This implementation is not connected to a server. The composition root supplies no parent repository, so it makes no API requests and shows an explicit secure-connection-pending state. Do not enable it until an approved non-production HTTPS API origin and parent test account are provided. Verify multi-child, unlinked-child, campus-mismatch, and account-switch behavior in staging before release.


## Verified elections API and mobile voter workspace

The existing I-LEARN API exposes a dedicated Elections module at `/v1/elections`. The Android voter workspace uses only these authenticated, campus-scoped routes:
- `GET /v1/elections/mine` — elections on the caller's sealed voter roll, with status and whether the caller has voted.
- `GET /v1/elections/:id/ballot` — positions and active candidates, without tally/results.
- `POST /v1/elections/:id/vote` — submits position/candidate selections; the backend checks the election status and time window, sealed-roll entitlement, already-voted flag, position limits and candidate validity.
- `POST /v1/elections/:id/verify` — verifies a one-time receipt and returns the ballot associated with that receipt.

Backend security properties verified in `ElectionsController`, `ElectionsService`, and `elections.integrity`:
- The voter roll is built server-side when an election opens. Eligibility is not accepted from the mobile request.
- Student, faculty, and parent are the voter-roll source roles. Student eligibility can be narrowed by level, grade, and program. Faculty and parent eligibility is role-based.
- A voter can cast only once. The service serializes casts with a row lock and uses a conditional voter-roll update as a second duplicate-vote guard.
- Ballot rows have no voter identity column. The receipt is returned once, stored only as a hash, and is not written into the audit log. A receipt is the only means of verifying the exact ballot later.
- Ballot sequence hashes form a tamper-evident chain. Closing checks the chain counter before sealing it.
- Results are withheld unless public under election settings or the caller manages the election. The mobile voter workspace does not call results or chain endpoints.
- Feature entitlement and campus isolation are enforced by the API; client-side role checks are only presentation safeguards.

The Android project now includes typed Retrofit contracts, DTO/domain mapping, a role-gated repository for STUDENT/FACULTY/PARENT, a voter workspace view model and Compose UI, and tests for the unconfigured state and unsupported-role denial. It lists assigned elections, displays positions/candidates, supports bounded selections and abstentions, submits ballots, and displays the receipt returned by the API.

The receipt is intentionally not persisted by the app and cannot be recovered from the API. The user must save the one-time code when it is shown. The verify form is available after the API reports that the caller has already voted. No candidate tallies, admin mutation routes, officer management, roll preview, open/close/publish/cancel, reactions, or audit-chain screens have been added to the mobile app yet.

This workspace is NOT connected to an API instance: the composition root passes a null repository, so no network request or ballot submission can occur. Do not connect to production for testing. Before enabling against an approved staging instance, verify student/faculty/parent eligibility, sealed-roll membership, time-window boundaries, double-submit/concurrency behavior, receipt display and recovery expectations, results visibility, campus isolation, and audit-chain integrity.


## Election commission / administration workspace

The election controller deliberately does not use a static role allow-list for per-election management. `GET /v1/elections/admin` filters the caller's list to elections they can manage: campus managers (`SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`) or explicitly appointed `ElectionOfficer` users. Each detail and mutation rechecks authorization inside the tenant-scoped service transaction. Officer appointment/removal and election creation are campus-manager-only.

The Android project now includes a management list backed by `GET /v1/elections/admin`; admin detail backed by `GET /v1/elections/:id/admin`; aggregate eligibility-roll preview via `GET /v1/elections/:id/roll`; integrity summary via `GET /v1/elections/:id/audit`; and explicitly confirmed open, close, publish, and cancel actions. The roll view displays aggregate role/level counts and eligible-without-login counts, never names or account identifiers. Lifecycle actions are still validated by the server.

The app intentionally does not show raw chain ballot selections, precise cast timestamps, voter identities, or receipt hashes. At that point, creation, configuration editing, position/candidate CRUD, officer appointment, and detailed results were not yet exposed. The later setup/roster section below records the initial creation and roster controls now added; full edit/delete forms and detailed results remain outstanding.

This workspace is NOT connected to an API instance. The composition root supplies a null repository; no election can be opened, closed, cancelled, or published from the current build. No production election or ballot data has been accessed or modified. Before staging activation, verify campus-manager vs officer authorization, officer scope, eligibility preview vs sealed roll, all lifecycle transitions, audit consistency alerts, and immutable ballot rules.

### Advanced election configuration and ballot editing

The commission screen now supports the backend's verified election PATCH /v1/elections/:id contract: title, description, schedule, resultsVisibility, and eligibility arrays eligibleRoles, eligibleLevelTypes, eligibleGradeLevels, and eligiblePrograms. The create form exposes the same eligibility filters. Values are comma-separated and sent as arrays; an empty field clears that filter. The UI explains that eligibility is immutable after the voter roll is sealed. The backend also checks that the end time remains after the start time.

Position creation and editing now expose all four verified scopes: CAMPUS, LEVEL, GRADE, and PROGRAM. The matching levelType, gradeLevel, or program discriminator is sent with the position. The backend validates scope consistency. Positions can be edited or deleted while configurable; deleting a position cascades its candidates, so the UI requires an explicit confirmation.

Candidate editing now covers display name, party, slogan, biography, and status (ACTIVE, WITHDRAWN, DISQUALIFIED). Candidate deletion also requires confirmation. These controls are only displayed for DRAFT/SCHEDULED elections; the backend remains the final authority and rejects any mutation outside its configurable state. Editing candidate details preserves the current status unless the administrator deliberately changes it.

The admin-detail mapper now retains election description/kind, position scope metadata/order/description, and candidate slogan/biography/order. This is required to reopen an editor without silently overwriting fields. These new forms remain dormant while the app composition root supplies a null election repository; no API calls or real-election mutations occur in the current app configuration.

### Election turnout, results, and integrity reporting

The election commission now has a reporting repository path for the backend's GET /v1/elections/:id/live, /results, and /chain endpoints. The live summary includes aggregate eligible/voted counts, turnout percentage, a trailing-window vote rate, and grouped turnout by voter role and student academic level. Results are mapped by position and candidate, including vote counts, percentage, shared rank, ballots with a choice, and abstentions. The app also reads the server's sealed-head comparison and chain recipe for the integrity summary.

The report UI deliberately renders aggregate results only. It does not display per-ballot selections, receipt hashes, or voter identities. The backend permits assigned election managers to inspect results and the chain before public publication; ordinary voters remain subject to resultsVisibility and the backend's public-results rule. A count mismatch or sealed-head mismatch is presented as an investigation warning, not silently treated as a pass.

Reporting is on-demand through a refresh control rather than continuous polling. The API/repository path is implemented, but the composition root still provides no connected ElectionAdminRepository. Therefore this UI currently makes no live requests and does not expose real election data. A staging API and test accounts are required before integration verification.

The chain summary distinguishes the server's cryptographic `valid` verdict from `matchesSealedHead`. Both must be true for the app to label the chain verified; a broken chain also displays the server-provided reason and first broken sequence when present. The mobile model intentionally does not retain or render the returned per-ballot selections. The admin detail endpoint does not return candidate slogans/biographies, so candidate edits omit blank optional profile fields rather than accidentally clearing data the app did not receive.


## School events and calendar — backend discovery and integration gate

The current I-LEARN API module inventory was inspected before adding an Android
calendar. It contains an announcements module, but no general-purpose school
events/calendar controller or route was found in the inspected module tree.
The Prisma schema has distinct `FormationEvent` and `AdmissionEvent` concepts;
these are specialized faith-formation and admissions records, not a verified
general school calendar. The Android app must not relabel either record type as
a campus-wide event feed.

### Safe current behavior
- Announcements remain available through the verified `GET /v1/announcements`
  contract and retain their published timestamp, audience, pinned state, and
  campus/network scope.
- An announcement's `publishedAt` is the time it was published, not an event
  start time. It must never be displayed as an event date.
- No event creation, RSVP, reminder, recurrence, or calendar-sync request is
  enabled from Android until a general event API is specified and reviewed.
- The Android composition root remains disconnected; no production request or
  school record access is performed.

### Proposed general event contract for backend review
A future campus-scoped event resource should define, at minimum:
- stable event ID, title, description, category, and optional image/attachment;
- start and end timestamps with an explicit timezone (school default
  `Asia/Manila`), plus all-day event semantics;
- venue or online meeting details;
- audience rules for roles and, where supported, academic level, grade,
  section, and department;
- draft, published, cancelled, and completed states;
- creator/updater audit metadata and campus tenant ownership;
- read/list/detail routes that enforce JWT role, audience, and tenant checks;
- management routes with explicit backend role policy;
- optional RSVP/attendance and reminder routes only after their privacy,
  duplicate-submission, and notification semantics are defined.

The mobile calendar should consume only published events visible to the signed-in
account. Filtering in the UI is presentation convenience, not authorization.
The server must enforce audience and tenant boundaries on every read and write.

### Android implementation gate
Do not add Retrofit paths based on guessed route names or guessed DTOs. Once the
backend exposes a reviewed general event contract, add typed DTOs, repository
methods, role/audience tests, and a calendar screen with month/agenda views.
Until then, the existing announcements feed is the only verified source for
school-wide updates; its publication dates must remain clearly labelled as
publication dates rather than scheduled activities.


## Applicant admissions portal (implemented, intentionally disconnected)

The anonymous applicant surface was inspected in
`apps/api/src/modules/admissions/admissions.public.controller.ts`,
`admissions.public.service.ts`, and `admissions.dto.ts`. It is separate from
the JWT-protected registrar desk. Its credentials are the applicant's access
keys, not a school login.

### Verified public routes

| Method | Route | Purpose | Credential |
|---|---|---|---|
| GET | `/v1/admissions/public/campuses/:code` | Resolve campus, current/next intake window, applicable requirements | Campus admission code in path |
| POST | `/v1/admissions/public/applications` | Create a draft | Body `{ campusCode }` |
| GET | `/v1/admissions/public/applications/:reference` | Resume draft | `x-draft-token` header |
| PATCH | `/v1/admissions/public/applications/:reference` | Save draft values as `{ values }` | `x-draft-token` header |
| POST | `/v1/admissions/public/applications/:reference/submit` | Submit a draft | `x-draft-token` header; body requires `consentName` |
| POST | `/v1/admissions/public/lookup` | Verify application reference + tracking code | Body `{ reference, code }` |
| GET | `/v1/admissions/public/applications/:reference/status` | Applicant status view | `x-tracking-code` header |
| POST | `/v1/admissions/public/applications/:reference/documents/:requirementCode` | Upload applicant document | Draft or tracking credential header; multipart `file` |
| POST | `/v1/admissions/public/applications/:reference/documents/:requirementCode/defer` | Defer an upload requirement | Draft or tracking credential header |
| POST | `/v1/admissions/public/applications/:reference/documents/:requirementCode/declare` | Record a DECLARE requirement | Draft or tracking credential header |

The public controller deliberately has no JWT guard. The campus admission code
gates draft creation, the draft token gates unfinished draft access, and the
tracking code gates submitted application status. Per-application secrets are
sent in headers, not URL query parameters. Unknown campus codes and invalid
applicant credentials use the same 404 response to reduce account/reference
enumeration. The server applies per-IP route rate limits and validates that a
draft's intake window is currently open for writes.

The landing response contains campus metadata, the server-evaluated intake
state, next-window information, and the window's configured requirements with
level/applicant-type applicability metadata. The mobile landing screen labels
those applicability rules; the server builds an applicant's actual checklist
for their selected level and applicant type. Draft data is saved through the
`values` object. The
applicant status payload includes the server-derived next action, decision note,
and document checklist. The server remains authoritative for level-specific
rules: JHS, SHS, and College have different required fields and combinations.

Applicant document uploads are capped at 5 MiB and the backend determines
allowed content from file bytes, not filename or client MIME type. PDF, JPEG,
PNG, and WebP are accepted by the inspected document pipeline; SVG is rejected.
The backend also provides defer/declare operations for applicable checklist
modes. The Android surface now includes a document picker for PDF/JPEG/PNG/WebP,
a camera-capture flow using a private FileProvider cache URI, a 5 MiB client
size ceiling, and per-requirement upload/defer/declare actions. The selected
bytes are read immediately from the content URI and are not persisted by the
app. The Android client additionally checks PDF/JPEG/PNG/WebP magic bytes before
creating the multipart request; it does not trust the file picker's MIME label
or extension as proof of content. The server repeats its own byte validation
and enforces its own size limit. Upload progress reports bytes written to the
OkHttp request sink; only the successful API response confirms receipt. The
selected byte array is cleared from memory after the request completes and is
not persisted by the app. Because the upload route has no idempotency key, the
admissions OkHttp client disables automatic connection retries. After a
transport interruption or server-side error the result is treated as
uncertain: applicants should resume the draft or refresh status before manually retrying, to avoid creating
a duplicate stored asset. Applicant response mapping uses the public checklist's
compact `fileName` / `uploadedAt` shape, not the registrar's richer
document-detail shape.

### Android implementation

- Added typed Retrofit declarations for campus resolution, draft creation,
  draft resume/save, submission contract, tracking lookup/status, document
  upload, defer, and declare.
- Added landing, draft, checklist, and status DTO/domain mappings.
- Added an applicant repository for campus resolution, draft creation,
  local draft resumption, draft saving, status lookup, multipart document upload,
  and applicant defer/declare actions.
- Added a separate AES-GCM credential store backed by Android Keystore. Draft
  tokens and tracking codes are kept encrypted in a separate preference file
  and under a separate Keystore alias from the signed-in user's JWT.
- Added native PDF/image selection and photo capture through a private
  FileProvider cache location, plus bounded in-memory reading and multipart
  upload. Per-document DEFER and DECLARE actions use the credential header
  corresponding to the saved draft or tracking code.
- Added the applicant admissions screen to the signed-out welcome flow. It
  presents intake details, requirements, draft resumption/editing, and status.
- Replaced free-text applicant type, school level, grade/year, and sex inputs
  with controlled choices. Choices mirror the backend applicant-type and level
  enums; grade/year options mirror the current JHS/SHS/College shape rules.
  Program, strand, track, and department remain free text because the API does
  not expose a canonical school catalogue to the mobile client. Changing level
  clears incompatible level-specific values. Birth date uses a native picker
  capped at the current date. Religion is explicitly optional and accompanied
  by a privacy note; the client does not require it.

- Offline applicant editing: the Android app checks validated network
  connectivity and displays an offline/reconnected notice. Form edits made
  against a loaded draft are saved locally in a separate AES-GCM encrypted
  Android Keystore-backed store, keyed to the application reference. This store
  contains only draft form values and the reference; it never stores access
  tokens or document bytes. A resumed draft restores matching unsent local edits
  without silently replacing them with the older server copy. Applicants can
  explicitly save pending edits when connected or discard them to return to the
  last server-saved values. A successful server save clears the local snapshot;
  network/service failures preserve it. This is device-local recovery, not
  cross-device sync or an offline submission capability.
- Applicant recovery/upload behavior: draft and tracking credentials remain
  encrypted in Android Keystore-backed storage. After an app/device restart,
  applicants can use Resume saved draft or Use saved code to fetch the latest
  server state. Upload progress reports bytes written to the HTTP request and
  is not a receipt. The client does not automatically retry a document upload.
  If the upload response is interrupted or the service fails, the app refreshes
  the checklist using the saved draft or tracking credential. If the refreshed
  state shows UPLOADED, it tells the applicant not to upload again; otherwise it
  instructs them to keep the original file and contact admissions before retry.
  If refresh also fails, the result remains explicitly unknown. Invalid selected
  file bytes are cleared from memory after validation failure; upload request
  bytes are cleared when the request completes.
- The applicant document checklist summarizes the admissions API's actual
  states: EXPECTED (action needed), DEFERRED (still outstanding), UPLOADED
  (upload or applicant declaration recorded, not school approval), REQUESTED
  (school-managed request), and unknown states (confirmation needed). Only
  required items are included in the counts. The UI does not infer registrar
  approval from an upload and does not claim submission eligibility.
- The applicant editor is organized into five steps: academic placement,
  learner details, home address, guardian/previous school, and documents/review.
  Moving forward saves the complete current draft through the existing PATCH
  endpoint; the wizard advances only after a successful save. The review step
  summarizes key fields and document checklist and provides a review checkbox.
  The checkbox is not legal consent and no submission endpoint is exposed in
  the app; online submission remains disabled pending a safe one-time tracking
  credential recovery design.
- Added unit tests for landing/status document DTO mappings, PDF/JPEG/PNG/WebP
  byte-signature checks, extension mismatches, the 5 MiB ceiling, secure HTTPS API
  client creation, and the disconnected ViewModel fallback.

### Submission safety hold

The mobile repository intentionally does not expose the one-way submit action
yet. The public controller currently creates a new idempotency UUID inside each
submit request. A retry after a lost response therefore does not reuse the same
client idempotency key, while the tracking code is returned only once and is
not recoverable from the stored hash. Before enabling mobile submission, the
backend should provide a retry-safe idempotency contract or a secure recovery
flow for the one-time tracking credential. Do not make automatic retries of
this submit route.

### Activation and verification status

The MainActivity composition root supplies
`ApplicantAdmissionsViewModel(repository = null)`. All applicant actions stay
disabled; no admission code, personal information, draft, document, or tracking
credential is sent to any API. The API factory requires an explicit HTTPS base
URL and contains no production host. Applicant APIs must only be activated
against an approved staging service and dedicated test intake. Android build
and tests remain unverified pending a complete successful CI run.


## Registrar admissions desk (read-only Android milestone)

The authenticated I-LEARN `AdmissionsController` and
`AdmissionsService` were inspected. The controller's read allowlist is exactly
`SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, and `DEAN`.
All five routes require a JWT and the explicit campus tenant context
(`x-tenant-id`):

| Method | Route | Android read use |
|---|---|---|
| GET | `/v1/admissions/windows` | Intake windows, dates, level types, cap/submission counts, applicant code |
| GET | `/v1/admissions/applications` | Searchable, filterable, paged applicant queue |
| GET | `/v1/admissions/applications/:id` | Application detail, personal/guardian details, checklist, activity trail |
| GET | `/v1/admissions/windows/:windowId/requirements` | Configured checklist lines for an intake window |

### Android implementation

- Added typed read-only API declarations, DTO/domain mappings, and repository
  methods for windows, queue, details, and requirement definitions.
- The repository requires both the encrypted signed-in JWT and an explicit
  campus ID; it has a local role guard matching the controller's read allowlist.
  Backend authorization and tenant isolation remain authoritative.
- Added a registrar workspace entry for exactly those five read roles.
- The screen includes intake window cards, applicant search, document progress,
  and application review detail with checklist and event history.
- Added unit tests for role allowlisting, queue/window DTO mapping, and the
  disconnected ViewModel fallback.

### Deliberate write-action boundary

The API exposes sensitive manager-only writes:
- `POST /v1/admissions/applications/:id/decision` — ACCEPT provisions a new
  Person/Student and may create an account/enrollment; WAITLIST, REJECT, and
  REQUEST_DOCS also change the applicant's official state.
- `POST /v1/admissions/applications/:id/reopen`.
- `POST /v1/admissions/applications/:id/documents/:documentId/status`.
- Window and requirement configuration writes.
- `POST /v1/admissions/campus-code/rotate` — invalidates the current applicant
  admission code for future starts.

The controller limits these operations to `SUPER_ADMIN`, `CAMPUS_ADMIN`,
and `REGISTRAR`. The present Android workspace deliberately exposes none of
them. A future decision UI needs explicit review confirmations, required
rejection/request-document notes, status transition handling, audit feedback,
and dedicated tests; ACCEPT additionally provisions a learner and must not be
triggered accidentally from a read workflow.

### Activation and verification

`RoleHomeScreen` creates the registrar ViewModel with a null repository.
Therefore the app makes no admissions-desk request, displays no real applicant
records, and cannot perform a school decision. The API factory requires an
explicit HTTPS URL and has no embedded production host. Do not inject the
repository until a dedicated staging API and authorized test staff account are
approved. Android CI currently fails before reporting job steps, so this code
is not yet build-verified.


### Applicant academic-placement validation

The mobile wizard now validates the placement selections before allowing the
applicant to leave the first step. It accepts only the verified applicant-type
enum values (NEW_STUDENT, TRANSFEREE, RETURNING), level values (JHS, SHS,
COLLEGE), and level/grade combinations: JHS G7-G10, SHS G11-G12, and College
1st-4th Year. Missing selections and cross-level grade combinations are shown
as a concise step-level error summary. Changing the level continues to clear
the previously selected grade and level-specific values.

This is a client-side usability check, not a replacement for backend DTO
validation. It intentionally does not invent required-field rules for learner,
address, guardian, or program details that are not established by the verified
contract. The server remains authoritative. Tests cover every supported grade
choice and invalid/missing placement combinations. Android build and test
execution remain unverified until CI provides a complete runner result.

### Applicant draft field validation

The verified `ApplicationDataDto` in I-LEARN's
`apps/api/src/modules/admissions/admissions.dto.ts` applies optional-field
validation: empty strings are transformed to `undefined`, so blank answers
skip field validators and do not overwrite previously saved values. The Android
wizard now mirrors the contract's per-field maximum lengths for academic
placement, learner details, home address, guardian, and previous-school data.
It also checks the API's ISO-8601 birth-date format and validates guardian email
only when the applicant supplies one.

No field is made mandatory by this client validator. In particular, blank
middle name, birth date, address, guardian contact, previous-school details,
and religion remain allowed at draft-save time. The API remains authoritative
for server validation and later submission/business rules. Validation is
recomputed from the current draft values and active wizard step, so correcting
a value clears its corresponding step warning without stale error state.
The wizard blocks moving forward only when the current step violates a
verified enum, format, or maximum-length constraint.

Unit tests cover blank optional values, maximum-length boundaries, valid and
invalid email/date inputs, and the placement step. Android build and test
execution remain unverified until a complete CI run or local build succeeds.

### Complete applicant draft review

The final mobile wizard step now presents a grouped review of all 28 fields in
the Android applicant draft model: academic placement, learner details, home
address, parent/guardian, and previous school. The summary preserves blank
answers as “Not provided” instead of silently omitting them, allowing the
applicant to spot omissions before saving the reviewed draft. Optional
religion remains explicitly labeled, and the review screen never displays the
draft access token.

The summary includes the campus, intake window, and application reference and
clearly labels the record as a draft that has not been submitted. Document
checklist progress and its school-approval caveat remain visible above the
review. The review acknowledgement still only enables saving the draft; it is
not legal consent and does not submit the application. The one-way submission
action remains disabled pending the previously documented tracking-credential
recovery design.

A pure summary builder keeps the displayed sections and field ordering
consistent, with unit tests asserting the five groups and complete coverage of
the current draft fields. Android build and test execution remain unverified
until CI provides a complete successful run.

### Applicant draft-save confirmation and recovery

The applicant ViewModel now uses explicit save states: local recovery saved,
local recovery unavailable, saving to the admissions service, server confirmed,
server confirmed with newer/local differences, and server save failed. The
screen labels these states separately; local device recovery is never described
as a school-confirmed save. An edit is marked as pending local recovery only
when the AES-GCM store write succeeds. If it fails, the app warns that the
latest value exists only in the open session. Clearing the encrypted snapshot
also checks the preferences commit result before the app reports the discard
as complete.

Resuming a draft no longer clears the local recovery snapshot as a side effect
of the generic request handler. The recovered local values are compared with
the server's returned values: a matching snapshot is redundant and can be
cleared; a different snapshot is restored as pending unsent edits. This avoids
discarding edits immediately after they have been recovered.

Draft saves now compare three versions: the values sent in the request, the
values returned by the admissions service, and the latest values still held by
the screen. The app labels a save as server-confirmed and advances the wizard
only when all three match. If the server returns different values, or the user
has made newer edits, the latest values are preserved in encrypted device
storage when possible and the wizard does not advance. Text fields are disabled
while a save is in progress, with the comparison retained as a second guard.

This comparison matters because the current I-LEARN `ApplicationDataDto`
transforms empty strings to `undefined`; blank answers skip validation and do
not clear previously saved values. The mobile app therefore warns when the
returned draft differs instead of silently replacing the applicant's entered
values with the server copy. Clearing an existing server value needs an
explicit backend contract change; the Android client does not assume that a
blank patch clears stored information.

Added pure unit tests for exact save reconciliation, server-return differences,
and edits changed after a save request began, plus a ViewModel test ensuring an
unconfigured edit is not presented as recoverable. Android build/test execution
remains unverified until a complete CI run or local build succeeds.


### Applicant local/server draft difference review

When encrypted device edits differ from the last server-saved draft, the
applicant screen now lists the exact fields that differ. Each row displays the
value held on this device and the value returned by the admissions service.
Blank values are explicitly shown as “Not provided.” The comparison is built
from the complete typed applicant draft model and does not change either copy.

The differences are shown only while unsent local edits are pending. The card
states that the device version has not yet been confirmed by the school. It
helps applicants understand server/local mismatches caused by the current
blank-answer patch semantics or by edits that remain unsent after a save.

This is a read-only comparison. It does not force a choice, delete data, or
submit the application. Unit tests cover identical records, single-field
differences, blank-versus-populated fields, and broad field coverage.
Android build and tests remain unverified until a complete runner result is
available.


## Current environment wiring — 26 November 2026

This section supersedes earlier milestone notes that described the app as disconnected; those notes are retained as milestone history only.

- The `qa` product flavor targets `https://i-learn-qa-api.vercel.app/` and installs as `ph.edu.sfc.connect.qa` / **SFC Connect QA**.
- The `live` product flavor targets `https://i-learn-api.vercel.app/` and installs as `ph.edu.sfc.connect` / **SFC Connect**.
- The main activity now constructs authentication, admissions, and role-workspace repositories from the selected flavor's API base URL. A Live build therefore signs in against the production I-LEARN auth service; it does not use QA credentials or data.
- The production API health endpoint `GET /v1/health/live` and database readiness endpoint `GET /v1/health/ready` both returned HTTP 200 on 26 November 2026; the latter reported `db: up`. This is an availability check only, not proof that each mobile workflow has been end-to-end tested.
- The production API deployment is one commit behind the source branch inspected on 26 November 2026; the only intervening commit was a browser route-check test change. The mobile client must still tolerate endpoint-level authorization and validation errors.
- Current mobile modules already have real API adapters/repository boundaries for authentication, announcements and notifications, academic catalogue, student portal, parent portal, elections and election administration, and admissions review. Availability of an adapter does not imply every corresponding web feature has been completed in mobile UI.
- Important remaining backend features requiring native mobile implementation and integration include faculty attendance and gradebook workflows, tasks and assessments, finance and statements, enrollment and learner records, excuse letters, staff/user administration, profile changes, audit/network/tenancy controls, media upload handling, and the remaining campus-specific settings and feature gates.
- The existing communication client covers announcements and notifications; it is not yet a full real-time peer-to-peer chat implementation. Do not present it as live chat.
- Production operations must be user-initiated, reviewed, and confirmed in the UI. Automated CI stays on QA and unit tests; do not run production mutations as a test. Mock GCash/Maya flows must remain disabled in the Live environment.

### CI tasks and artifacts

The Windows self-hosted runner builds and tests:

- `gradle :app:testQaDebugUnitTest :app:testLiveDebugUnitTest`
- `gradle :app:assembleQaDebug :app:assembleLiveDebug`

It uploads `sfc-connect-qa-debug` and `sfc-connect-live-debug` separately. The Live debug APK is suitable for direct phone installation for controlled school-account testing. It is debug-signed and is not the final store/release signing configuration.
