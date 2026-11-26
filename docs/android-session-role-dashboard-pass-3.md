# Android Session, Environment and Role Dashboard Review — Pass 3

**Inspection date:** 2026-11-26  
**Branch:** `feat/live-school-api-premium-brown-ui`  
**Scope:** Static inspection of Gradle product flavors, app composition root, auth/session implementation, secure token storage, role service catalog, and the active CI job. No APK install, device test, API mutation, or production write was performed.

## Environment and sign-in wiring

- `app/build.gradle.kts` defines separate `qa` and `live` product flavors.
- QA base URL: `https://i-learn-qa-api.vercel.app/`; QA application ID suffix: `.qa`.
- Live base URL: `https://i-learn-api.vercel.app/`; no application ID suffix.
- `MainActivity.kt` reads only `BuildConfig.API_BASE_URL` for the selected flavor and constructs the authentication repository when that URL is nonblank.
- `SignInViewModel` is configured with `signInEnabled = authRepository != null`. Thus the current source does wire sign-in for both configured flavors. This supersedes older wording in `docs/api-integration.md` and the initial audit notes that described sign-in as disabled.
- Sign-in calls `POST v1/auth/login`; session restoration calls `GET v1/auth/me` with the bearer token.
- The returned access token is stored encrypted using AES-GCM with an Android Keystore-managed key. The token itself is not stored as plaintext in preferences.
- Sign-out clears local token/offline session state. The inspected API interface does not declare a remote logout endpoint.
- A saved offline session can be shown read-only if session verification fails due to connectivity/service unavailability. A 401 clears the local token and cached session.

## Role dashboard crosswalk — current implementation is incomplete

The current `RoleHomeScreen.kt` service catalog has shared destinations for Home, Services, Inbox and Profile, plus these feature routes: Student, Faculty, Parent, Academics, Elections, Election Admin, Admissions Admin, Tasks, Attendance, Gradebook and Excuses.

Observed role-driven service rules:
- Student and Faculty receive a student/faculty workspace respectively.
- Parent receives the family workspace.
- Students and Faculty receive Tasks; Faculty receives Attendance.
- Gradebook and excuse review are exposed to a hard-coded set: Faculty, Super Admin, Campus Admin, Registrar, Principal and Dean.
- Parent receives excuse-letter submission.
- Student, Faculty and Parent receive voter-facing Elections.
- Academic catalogue and admissions desk are exposed using helper role predicates.
- Any role mapped to the generic Administration destination receives Election Commission.
- All roles receive Updates & Inbox.

Important gaps:
1. `ACCOUNTING`, `FFC` and `HR_OFFICER` have no dedicated finance-office, faith-formation or HR service in this catalog.
2. There are no dedicated mobile workspaces in the inspected navigation for network/campus administration, user administration, SIS/registrar records, finance office, HR, faith formation, audit/compliance, campus settings or feature-flag controls.
3. The Administration destination is too coarse to establish distinct Super Admin, Campus Admin, Registrar, Principal, Dean, Accounting and HR workflows. A single generic destination is not role parity.
4. Hard-coded client role lists are not a substitute for server permissions. Every route and action must be reconciled with actual service/controller authorization and data scope.
5. The role catalog must be driven by canonical server role definitions and fail closed for unknown role values.

## CI status at inspection

- GitHub Actions Android CI run: `45780399767`, run number `410`.
- The job `Build and test` is running on the configured runner at the time of inspection.
- Completed successfully: job setup, source checkout, Gradle performance profile selection, JDK selection, Android SDK setup, Android SDK component installation, and dependency-repository DNS/HTTPS check.
- Currently in progress: `Install cached Gradle 8.13`.
- Not yet run at inspection: Gradle configuration verification, unit tests, APK assembly, QA APK artifact upload, Live APK artifact upload.
- Therefore there is no verified new APK artifact and no build/test pass claim yet. The laptop being online makes the self-hosted runner available, but the CI job must still finish successfully.

## Security and tenant notes

- The API client factory enforces HTTPS, rejects URL user-info/query/fragment, and requires a trailing slash.
- The app currently supplies the campus context from the authenticated user object to role repositories. The login/current-user DTOs map `campusId` returned by the server. Continue to treat this value as server-issued context only; never expose a user-editable campus selector as authority.
- Server-side RBAC, tenant scoping, ownership, relationships, workflow state and feature flags remain authoritative.
- Do not test votes, grade changes, payment operations, admissions decisions, enrollment, or administrative mutations against production.

## Next audit work

1. Trace every Android API method through repository, ViewModel and UI event to determine whether it is actually usable.
2. Complete the 11-role × feature × action × scope matrix from web controller/service evidence.
3. Prioritize student/faculty task lifecycle, faculty attendance and gradebook gaps, registrar admissions actions, and parent services.
4. Add missing role-specific administration and office workflows only after verifying web DTOs, service rules, feature flags and tenant scope.
5. Once CI succeeds, install the QA APK on a device and verify login, session restore, role dashboard and safe read workflows using isolated QA accounts.
