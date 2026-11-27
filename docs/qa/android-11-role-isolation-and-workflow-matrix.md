# Android 11-Role Isolation and Workflow QA

## Purpose and safety boundary

This plan covers the single SFC Connect Android application and its 11 authenticated school roles. The mobile client is a presentation and transport layer; I-LEARN API authentication, role authorization, campus tenancy, record ownership, and database policies remain authoritative.

All automated integration identities and records must be synthetic and disposable. Use only the QA flavor and the isolated QA API/database. Do not point tests at the Live flavor, production Vercel API, or production Neon branch. Do not use live student, parent, employee, finance, grade, attendance, election, or admissions records.

Current Android QA API configured in the QA product flavor: `https://i-learn-qa-api.vercel.app/`.

## Canonical roles

| Role | Positive coverage expected | Negative coverage expected |
| --- | --- | --- |
| `SUPER_ADMIN` | Network overview, campus governance/audit, academics, admissions, SIS, teacher task tools, staff oversight/scanning, gradebook read/write, finance, Faith Formation, excuse review | Must still be rejected for records outside its authenticated school organization/tenant; must not bypass ownership or workflow-state checks |
| `CAMPUS_ADMIN` | Campus audit, academics, admissions read/write, SIS read/write, teacher task tools, staff oversight/scanning, gradebook read/write, finance, Faith Formation, excuse review | No cross-campus access by changing `x-tenant-id`; no network-wide rollup unless a separate network permission exists |
| `REGISTRAR` | Academic catalogue, admissions read/write, SIS read/write, task tools, staff oversight/scanning, gradebook read/write, excuse review | No finance office, Faith Formation, network overview, or audit access |
| `PRINCIPAL` | Academic catalogue, admissions read, SIS read, task tools, staff oversight, gradebook read, audit, excuse review | No admissions/SIS write, gradebook write, finance, Faith Formation, or network overview |
| `DEAN` | Academic catalogue, admissions read, SIS read, task tools, staff oversight, gradebook read, excuse review | No admissions/SIS write, gradebook write, finance, Faith Formation, audit, or network overview |
| `FACULTY` | Own academic catalogue, own teaching task tools, class attendance, own staff attendance, attendance scanner, gradebook read/write for authorized loads, excuse review, assigned election duties | No registrar/admissions/finance/Faith Formation/audit/network-wide services; no other teacher's classes or grade loads |
| `STUDENT` | Own student portal, own tasks, eligible elections, coursework image attachment upload | No parent/staff/admin workspaces; no other student's profile, tasks, grades, attendance, finance or attachments |
| `PARENT` | Own guardian-linked children, child details, excuse letters/summary, eligible elections | No unrelated child, student-only task submission, faculty, registrar, finance-office, audit or staff tools |
| `ACCOUNTING` | Finance office and own staff attendance | No admissions/SIS/gradebook/Faith Formation/audit/network overview; no cashier or payment mutation from another campus |
| `FFC` | Faith Formation and own staff attendance | No finance/admissions/SIS/gradebook/audit/network overview; no unrelated learner records |
| `HR_OFFICER` | Network overview and authorized audit scope; own staff attendance | No finance/admissions/SIS/gradebook/Faith Formation; network visibility must remain inside the user's authorized school organization |

The test source defines the role list once in `RoleAccessPolicy.qaRoles`. Role permissions are tested as a complete 11-role matrix. These are mobile-side early-rejection rules only; every negative test must also be repeated against the API using a valid QA JWT.

## Isolated tenant fixture design

Provision two QA campuses under the test school organization (Campus Alpha and Campus Beta), plus a separate synthetic organization/tenant for the external-tenant boundary test. Create disposable test identities for the required roles at each campus. Use a `.test` email domain, synthetic passwords, and test-only records. Never seed or copy real school data.

Each campus should contain synthetic records for:

- One JHS class (for example, a Grade 7 section) and student.
- One SHS class (for example, Grade 11 with a QA-only strand/program marker) and student.
- One College program/year-level section and student.
- A teacher, a registrar, a campus administrator, a principal/dean, an accounting user, an FFC user, an HR user, and a parent linked only to that campus's synthetic learner(s).
- Synthetic academic years/terms, subjects, teaching loads, tasks, attendance, gradebook entries, admissions applications, and finance balances/receipts with unmistakable `QA-` identifiers.

### Required server-side campus isolation probes

For each campus-scoped API family, sign in to Campus Alpha and request the same route using Campus Beta's tenant header. Verify that the request is rejected (normally 403 or a non-disclosing 404) and returns no Beta records. Repeat from Beta toward Alpha. Repeat with an external-tenant ID. Also attempt to change the tenant header on write operations; verify no record is created, updated, voided, refunded, graded, or uploaded in the other campus.

At minimum cover: academic catalogue, admissions desk, enrollment/SIS, attendance, audit, notifications/announcements, elections, excuse letters, Faith Formation, finance, media, parent portal, student portal, and tasks. Each API method in these campus-scoped Retrofit interfaces is contract-tested to include `x-tenant-id`; that verifies the client transport contract, **not** backend denial.

Ownership probes:
- Student endpoints must resolve the student from the signed-in JWT subject. A client must not be able to supply another student's ID to read private student portal data.
- Parent child-detail calls must reject a child not linked to the authenticated guardian, even when the child ID is valid.
- Faculty task, attendance, and gradebook actions must be confined to assigned teaching loads and sections.
- Registrar/admissions/finance writes must reject foreign-campus record IDs even when the caller changes the tenant header.
- Campus Admin/Principal must be campus-scoped. Super Admin and HR network-level endpoints, where explicitly allowed, must return only campuses belonging to the authorized school organization, never unrelated tenants.

## Academic-level differentiation

The QA fixture must include all three supported campus levels at both test campuses:

| Level type | Example QA data | Required assertions |
| --- | --- | --- |
| `JHS` | Grade 7 QA section/student | JHS filters return only JHS rows; grade-level, attendance, task, schedule, and gradebook contexts match the student's JHS section |
| `SHS` | Grade 11 QA section/student with synthetic strand metadata | SHS filters do not leak JHS/College rows; SHS learner, strand/program metadata, tasks, subjects, and grades remain aligned |
| `COLLEGE` | QA degree/program section and year-level student | College queries and schedules preserve program/year-level values; no JHS/SHS section or grade records appear |

For each level, exercise registrar directory/enrollment filters, teacher assigned sections and subjects, task publish/submit/grade, roll-call roster, student schedule/grades/attendance, parent child detail, and level-specific finance/assessment reporting where the school API supports it. Check both campus isolation and level isolation at the same time. Do not infer academic level from a display label; assert the API's canonical `levelType` and associated section/program values.

The mobile Enrollment API exposes `levelType` on the directory and enrollment requests, and `gradeLevel` on the directory. The contract test asserts these filters exist. Actual filtering correctness still requires the seeded QA API tests described here.

## Workflow and failure matrix

| Workflow | Positive path | Negative/failure path |
| --- | --- | --- |
| Sign-in/session | Normalize email, authenticate QA account, persist token in Keystore, cache validated identity | Invalid credentials (401), forbidden account (403), rate limit (429), malformed response, 5xx, lost connectivity |
| Session expiry | Expired access token is rejected; app clears token and cached identity and returns to sign-in | Never keep the prior user active after 401; verify account-scoped offline snapshots are cleared |
| Offline read-only | Recent validated identity and encrypted snapshot (maximum age 24 hours) allow offline viewing only | No offline write queue; no payment, grade, attendance, admissions, task, vote or attachment mutation while offline; stale cache is rejected |
| Account switching/sign-out | Sign out removes token and user-specific cached snapshots; next account starts clean | Previous student's/parent's cached data must not appear after another identity signs in |
| Tasks and attachments | Student can submit a supported coursework image through authenticated multipart API | Other roles denied; missing campus/token, empty file, unsupported MIME, >5 MiB, server 401/403/413/429/5xx and network loss handled; no silent replay of an upload whose commit status is unknown |
| Attendance | Faculty records attendance only for an assigned class/date; staff sees own attendance and permitted oversight roles see campus day list | Wrong role, wrong campus, unassigned class, invalid date, duplicate/conflicting mark, 401, 409, 429, 5xx and network interruption |
| Grading | Authorized teacher records scores for assigned load; permitted reviewers read the sheet | Unauthorized role, wrong load/section/campus, locked record (409), empty submission, invalid values, session expiry, service errors |
| Admissions/SIS | Registrar creates/updates synthetic admissions/enrollment records; permitted reviewers read them | Principal/Dean read-only; student/parent/faculty/accounting/FFC/HR denied; foreign campus record IDs rejected |
| Finance | Accounting creates synthetic assessments, records payment, confirms pending entry, issues replacement OR, and exports report | Wrong role/campus, duplicate POST, stale balance, void/refund reason missing, invalid payment amount, 401/403/409/429/5xx; no live finance writes |
| Faith Formation | FFC can read its campus overview, events, sacrament and service-log information | Non-FFC/non-admin roles denied; foreign-campus learner/event IDs rejected |
| Audit/network | Only permitted roles receive the correct campus or network-scope report | Tampered tenant, disallowed roles, unauthorized external tenant, missing campus for campus-only roles |
| Parent/student privacy | Student sees its own record; parent sees only linked child data | Arbitrary student/child IDs, copied/deep links, stale account cache, campus-header tampering |
| Voting/elections | Eligible users see their ballot and one valid vote; appointed officers manage only assigned elections | Ineligible voter, wrong role, duplicate/replay vote, cross-campus election ID, closed/published/locked election mutation |
| Communication | Announcements/notifications are tenant-scoped and read state belongs to the authenticated account | Unauthorized campus ID, invalid notification ID, session expiry, network outage; messaging permissions require server-side participant policy |

### HTTP and transport error expectations

Exercise at least 400, 401, 403, 404, 409, 413, 429, and representative 500/503 responses. The app must show a recoverable, role-appropriate message; preserve unsent form state where safe; never render stack traces, tokens, signed URLs, or private server details. A retry is appropriate for safe reads. Non-idempotent writes (payments, grade writes, votes, attendance marks, admissions changes, file upload) must not be automatically replayed when the request outcome is uncertain. Use a server idempotency key or a read-after-timeout reconciliation flow before the user retries.

### Offline and session expiry

The app's current offline session window is 24 hours and the cached identity is read-only. Verify online-to-offline, expired-cache, account-switch, sign-out, and reconnect transitions. A cached offline session must never send mutations. Reconnect must validate the server session before the user can resume writes. A 401 from `/v1/auth/me` clears the token and offline identity; a 403 is not silently converted to an offline session.

## Accessibility acceptance

The emulator suite currently exercises the role service catalog for all 11 identities, checks visible service titles and click actions, and uses 150% text scale. Expand accessibility verification to every protected feature screen before release.

Manual/automated acceptance checklist:
- TalkBack can reach every actionable control in logical reading order; visible text and controls have meaningful accessible names.
- Decorative icons are excluded from the accessibility tree; informative icons have descriptions.
- Compose semantics expose click actions on service cards, action buttons, fields, tabs, dialogs, and error/retry controls.
- Text remains readable at 150% and 200% font scale without clipping, overlapping, or hiding primary actions; portrait and landscape layouts remain usable.
- Color contrast meets WCAG AA (4.5:1 for normal text and 3:1 for large text/essential non-text UI indicators); color is not the only status cue.
- Interactive touch targets are at least 48 dp where practical; focus indicators and keyboard/D-pad traversal work.
- Validation, upload progress, network failure, session expiry, and success messages are announced to assistive technology.
- Dialogs restore focus appropriately, and back navigation does not lose entered data unexpectedly.

## Automation implemented in this branch

- A single `RoleAccessPolicy` supplies the mobile role allow-lists; repository guards and service-catalogue navigation use it.
- `RoleAccessPolicyMatrixTest` exercises every listed permission against all 11 canonical roles and rejects unknown/non-canonical roles.
- `AuthRepositoryFailureAndSessionTest` covers token clearing on 401, forbidden response handling, cached read-only identity fallback on connectivity/5xx, sign-out cleanup, email normalization and password-buffer zeroing.
- `MediaUploadPolicyTest` covers Student-only upload, campus/token requirements, MIME allow-list, empty/oversize files, multipart campus/bearer scope, server error mapping and no automatic retry after an ambiguous network failure.
- `TenantHeaderContractTest` checks the Retrofit request contract for all campus-scoped API services and verifies that network summary is intentionally not campus-header scoped; it checks the JHS/SHS/College query filters.
- `RoleDashboardAccessibilityTest` exercises the real Compose service catalog across all 11 roles, verifies allowed links and denied links, checks click semantics and tests enlarged text scale.
- `.github/workflows/android-isolated-role-qa.yml` builds and runs the connected QA instrumentation suite on the self-hosted Android emulator without uploading artifacts or using the physical phone.

## Release acceptance and current evidence status

Do not mark role/campus/academic-level QA complete based on client unit tests alone. The CI unit matrix and emulator test must pass, then the isolated backend must pass the two-campus and three-level probes with dedicated QA identities. Save test evidence with run IDs, role, campus, level, API route, expected status, actual status, and synthetic record IDs.

**Not yet evidenced by this plan alone:** authenticated server-side cross-campus denials, actual JHS/SHS/College data correctness, every feature's full API lifecycle, physical-device TalkBack behavior, real file storage cleanup, and all failure modes across every API route. These require seeded non-production fixtures and execution against the isolated API. No production accounts/data are an acceptable substitute.
