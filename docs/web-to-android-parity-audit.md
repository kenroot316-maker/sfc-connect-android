# I-LEARN Web-to-Android Feature Parity Audit

**Status:** Baseline audit started — NOT complete  
**Source branch:** `main` in `kenroot316-maker/i-learn`  
**Android branch:** `feat/live-school-api-premium-brown-ui`  
**Audit date:** 2026-11-26

## Purpose and completion rule

This audit is the source of truth for bringing SFC Connect to functional parity with the applicable live I-LEARN system. A mobile feature is not complete merely because a screen, DTO, Retrofit interface, or repository exists.

Each feature must be traced through:

1. The web route/page and navigation entry.
2. The canonical role(s), permission/action, data scope, campus/tenant context, and feature-flag requirements.
3. The API controller route, DTO/validation, service/business rules, and database entities.
4. The Android screen and complete user workflow.
5. The Android API/repository integration and error/loading/empty states.
6. Automated tests plus QA end-to-end verification; production checks are read-only unless an explicitly approved, user-initiated operation is being tested.

### Status vocabulary

- **Not audited** — source evidence has not yet been inspected.
- **Not started** — required mobile workflow is absent.
- **UI only** — screen exists but no verified backend operation.
- **Contract only** — DTO/API declaration exists; not integrated into an active workflow.
- **Partially wired** — some operations work, but workflow or role coverage is incomplete.
- **QA verified** — complete workflow passed against isolated QA with correct authorization and tenant scope.
- **Production verified** — safely verified against production; never inferred from health checks.
- **Not applicable** — documented reason why a web function is not suitable for native mobile.

## Canonical roles — confirmed from shared source

Source: `packages/shared/src/roles.ts` and `docs/03-feature-catalog-and-modules.md`.

| Role key | Canonical label | Mobile parity |
|---|---|---|
| `SUPER_ADMIN` | Super Admin (network level) | Not audited |
| `CAMPUS_ADMIN` | Campus Admin | Not audited |
| `REGISTRAR` | Registrar | Not audited |
| `PRINCIPAL` | Principal (Basic Ed) | Not audited |
| `DEAN` | Dean (College) | Not audited |
| `FACULTY` | Faculty | Not audited |
| `STUDENT` | Student | Not audited |
| `PARENT` | Parent/Guardian | Not audited |
| `ACCOUNTING` | Accounting/Cashier | Not audited |
| `FFC` | Faith Formation Coordinator | Not audited |
| `HR_OFFICER` | HR Officer | Not audited |

Unknown server role values must fail closed to an access-review state. Client-side role visibility is presentation only; API authorization remains authoritative.

## Web feature inventory — source-backed scope

The feature catalog documents canonical modules M1–M15 and 174 numbered core features (82 Must, 69 Should, 23 Could across the catalog's planned phases). The API module map and README contain later implementation milestones and additional modules. These sources do not have identical status snapshots; therefore the implementation state of every feature must be verified from current code and tests, not inferred from the roadmap or README.

| Module | Domain | Web/API evidence to inspect | Android baseline from current integration notes |
|---|---|---|---|
| M1 | Tenancy, organization, campus, academic year/term, feature flags | tenancy controllers/services, campus settings, tenant middleware, feature gates | No complete admin control parity demonstrated |
| M2 | Authentication, identity, RBAC, sessions | auth controller/guards, roles, permissions, account lifecycle | Login/session foundation documented; refresh and remote logout absent in inspected API contract; current PR wiring still requires CI/device verification |
| M3 | Student information system | students, guardians, documents, enrollment, movement, imports | Student portal/parent summaries exist in parts; full registrar SIS administration not demonstrated |
| M4 | Admissions and registrar | public intake, windows, applications, requirements, decisions, enrollment provisioning | Applicant and registrar flows are partial; submission/decision boundaries are deliberately restricted in documented milestones |
| M5 | Academic management | years, terms, sections, subjects, loads, curriculum and setup | Read contracts/repository and some screens documented; full setup and role-specific learner views need verification |
| M6 | Attendance | learner/staff attendance, sessions, scans, ledgers, reports | Faculty attendance work is present in branch history; end-to-end QA and all-role parity not yet proven |
| M7 | Grading and assessment | gradebook, component rules, assessment, grade locks, reports | Faculty gradebook work is present; student/parent visibility and all write workflows need verification |
| M8 | LMS-lite | tasks, activities, projects, quizzes, submissions, files, grading | Tasks module is in progress; complete detail, submit, grading and attachment workflows require verification |
| M9 | Finance and billing | assessments, balances, payments, receipts, cashier operations | Student finance read-only slice documented; cashier/admin writes and payment integrations not demonstrated |
| M10 | HR and faculty management | staff records, credentials, loads, HR processes | Faculty workspace/attendance slices exist; HR Officer and staff lifecycle parity not demonstrated |
| M11 | Faith formation | campus Catholic toggle, formation records and access controls | Not audited; must honor campus toggle and sensitive-data controls |
| M12 | Communication and portals | announcements, notifications, messaging, audience and permission rules | Announcements/notifications documented; full peer-to-peer real-time chat is explicitly not implemented |
| M13 | Compliance and reporting | SF forms, DepEd/CHED reports, exports, certificates | Not audited; report generation/download/share workflows not demonstrated |
| M14 | Analytics, BI and AI | dashboards, analytics, alerts, feature gates | Not audited |
| M15 | Extended campus suite | per-submodule services from catalog | Not audited; applicability must be confirmed against the live campus configuration |
| M16 | Elections (additional subsystem) | election setup, eligibility, ballot, receipts, tally, audit and integrity | Election and election-admin screens/adapters documented; full safe end-to-end role verification outstanding |
| M17 | Academic tasks (additional subsystem) | teacher task board, learner tasks, submission, quiz, grading bridge | Task UI/API slices exist; complete mobile lifecycle not yet proven |
| Cross-cutting | Profiles, media, audit, files, notifications, feature flags, tenant controls | shared services and all relevant controllers | Profile/media and cross-cutting controls require separate inventory and verification |

## Known Android integration boundaries from `docs/api-integration.md`

The current Android integration notes explicitly record:

- API declarations/repositories for authentication, announcements/notifications, academic catalogue, student portal, parent portal, elections/election administration, and admissions review.
- The existence of an adapter does not prove a complete mobile screen or active workflow.
- Communication currently covers announcements and notifications, not real-time peer-to-peer chat.
- Additional native work is explicitly listed for faculty attendance and gradebook, tasks/assessments, finance/statements, enrollment/learner records, excuse letters, staff/user administration, profile changes, audit/network/tenancy controls, media upload, campus settings and feature gates.
- Admissions decision writes, applicant submission and other sensitive operations have documented safety boundaries and must not be enabled without contract, authorization, confirmation and tests.
- Production API health/readiness HTTP 200 is an availability check only, not feature-level verification.
- QA and Live product flavors are documented, but the current PR's CI must complete and controlled handset tests must be recorded before build/device readiness can be claimed.

## Required audit work — remaining

1. Enumerate every actual web route (including dynamic routes), navigation item, page action, modal, form, tab, filter, export, upload and workflow.
2. Enumerate all API controllers/routes, role decorators/guards, DTOs, service methods, feature gates, tenant scopes and relevant Prisma models.
3. Reconcile actual implemented endpoints against the feature catalog, README and module map; explicitly mark stale/planned/documented-only features.
4. Build a role × feature × action × data-scope matrix for all 11 canonical roles.
5. Inspect the Android branch file-by-file and map every route/action to a native screen and endpoint.
6. Add an individual parity row for every web workflow, with endpoint contract, mobile status, tests, and evidence links.
7. Verify each supported workflow in QA for every authorized role and confirm unauthorized roles are rejected.
8. Run regression checks for JHS, SHS and College where behavior differs.
9. Verify offline behavior, sensitive data handling, session expiry, media/file flows, push notifications and accessibility.
10. Only after QA parity is proven, conduct controlled production smoke tests without synthetic or destructive writes.

## Safety constraints

- Never connect Android directly to Neon/PostgreSQL; use the authenticated HTTPS API.
- Never run destructive seed/verification scripts against production.
- Do not run automated production writes, votes, payment operations, grade changes, admissions decisions, enrollment changes, or admin mutations.
- Preserve production records. Use isolated QA fixtures for mutation testing.
- Do not claim feature parity, build success, or production verification without reproducible evidence.

## Latest verification update — 2026-11-26, inspection pass 3

- The current source does wire sign-in for both configured product flavors: QA uses `https://i-learn-qa-api.vercel.app/` and Live uses `https://i-learn-api.vercel.app/`. `MainActivity.kt` creates the auth repository from the selected `BuildConfig.API_BASE_URL`; `SignInViewModel` enables sign-in when that repository exists. This corrects older documentation that described sign-in as disabled.
- Authentication source path inspected: `POST /v1/auth/login`, `GET /v1/auth/me`; the access token is encrypted using AES-GCM with an Android Keystore key. Local sign-out clears local credentials; no remote logout endpoint was found in the inspected interface.
- Role dashboard inspection confirms only a limited set of workspaces and services are currently exposed. Dedicated Accounting, HR Officer, Faith Formation Coordinator, finance-office, HR, faith-formation, full registrar/SIS and superadmin/campus administration workspaces are not demonstrated in the inspected navigation. See `docs/android-session-role-dashboard-pass-3.md`.
- Current GitHub Actions run `45780399767` (run #410) is in progress on the self-hosted runner. At the latest inspection, Gradle 8.13 installation was still running; Gradle configuration verification, unit tests, APK assembly and artifact uploads had not yet run. No new APK/build success is verified.
- Controlled handset login and role-workflow testing remain outstanding. The complete live route/API/permission inventory and per-feature Android mapping remain to be performed.

**This document is a working baseline, not a declaration that the audit is complete.**


See [`docs/android-session-role-dashboard-pass-3.md`](android-session-role-dashboard-pass-3.md) for the detailed pass-3 evidence and remaining role-dashboard gaps.
