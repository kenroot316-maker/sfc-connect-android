# Android Domain API Coverage — Inspection Pass 2

**Android branch:** `feat/live-school-api-premium-brown-ui`  
**Web API:** `kenroot316-maker/i-learn` `main`  
**Inspection date:** 2026-11-26  
**Scope:** Android Retrofit interfaces, selected composition/navigation files and API method declarations. This is a static source review, not a runtime test.

## Repository inventory observation

The recursive Android branch tree at commit `5149ec3282fa7e012b9b63611efc61ebfb09f5f9` contains 160 tracked files. It includes domain API/repository/UI packages for academic catalogue, admissions, attendance, authentication, communication, elections, excuses, grading, parent/student portals and tasks. The presence of a package or screen does not establish complete web parity.

## API coverage by domain

| Domain | Android API declarations inspected | What is present | Known gaps against web controller inventory |
|---|---|---|---|
| Auth | `AuthApi.kt` | POST login; GET current user | Password-change API not declared in inspected interface. Token lifecycle is documented separately; production sign-in/runtime still requires verification. |
| Academic | `AcademicApi.kt` | GET years, sections, subjects, faculty, loads | No writes, terms, overview or academic announcements in inspected interface. |
| Applicant admissions | `AdmissionsApi.kt` | Public campus resolve, draft create/read/update, submit, lookup/status, upload/defer/declare documents | Broad public workflow coverage declared; DTO validation, upload transport and end-to-end QA still unverified. |
| Registrar admissions | `AdmissionsAdminApi.kt` | GET windows, applications, detail, requirements | No decision, reopen, campus-code rotation, requirement create/update/delete, or document-status action declared. Admin API is explicitly read-only. |
| Attendance | `AttendanceApi.kt` | GET roster; POST mark | Sessions, close, scan, recent scans, scan logs, staff self-service/oversight absent from inspected interface. |
| Grading | `GradingApi.kt` | GET sheet; POST scores; POST finalize | Lock/unlock, review, reviews list, unlock requests/decision, subject groups absent from inspected interface. |
| Student elections | `ElectionsApi.kt` | GET mine/ballot; POST vote/verify | Reactions and other voter-facing routes not declared in inspected interface. |
| Election administration | `ElectionAdminApi.kt` | Create/update election; positions/candidates/officers CRUD subset; admin list/detail; roll/results/chain/audit/live; open/close/publish/cancel | Controller routes for additional audit/export/config flows should be reconciled individually; QA safety and service-scope checks not verified. |
| Communication | `CommunicationApi.kt` | GET notifications/unread-count/announcements; POST mark-read/read-all | No announcement create/suspension workflows or real-time direct messaging declared. |
| Excuses | `ExcusesApi.kt` | GET list/summary/mine; POST submit/decide | Appears to cover controller's listed operations; DTO/service state transitions and QA unverified. |
| Parent portal | `ParentPortalApi.kt` | GET children and child detail | Parent payment routes and any other child service routes are not declared here. |
| Student portal | `StudentPortalApi.kt` | GET profile, schedule, grades, attendance, finance | Faith and payment create/confirm routes are not declared here. |
| Tasks | `TasksApi.kt` | GET student list and faculty list | Task details, loads/learner context, task authoring, publish/archive, boards, grading, overrides, questions, analytics, push-to-gradebook, student start/autosave/submit are absent from inspected interface. |

## Composition and navigation observations

- `RoleWorkspaceRepositories.kt` defines adapters for communication, academic, student, parent, elections, election admin, admissions admin, tasks, attendance, grading and excuses.
- `MainActivity.kt` constructs these repositories from the selected API base URL and authenticated session. The selected product flavor controls the API environment; verify exact Gradle flavor values before distributing builds.
- `RoleHomeScreen.kt` defines navigation destinations for Home, Services, Inbox, Profile, Student, Faculty, Parent, Academics, Elections, Election Admin, Admissions Admin, Tasks, Attendance, Gradebook and Excuses.
- The app's canonical role model includes 11 server roles. This inspection does not prove every role has all appropriate web capabilities or that role dashboards are complete.
- No dedicated Android API/repository family for HR, finance-office, faith formation, audit, tenancy/campus administration, network/superadmin controls, user administration, media, enrollment or student records administration was found in the API tree slice inspected. Some may be represented through other abstractions or remain unimplemented; they must be checked against the full tree and actual wiring before final classification.

## Critical implementation and safety notes

1. Client role checks improve navigation only. The backend must enforce all role, campus, record ownership, relationship, workflow-state and feature-flag checks.
2. The Android APIs currently pass `x-tenant-id` as a campus ID in several interfaces. The app must derive this only from authenticated server-issued session context; user-editable campus IDs must never be trusted.
3. Election vote, election administration, grading, finance, admissions decisions, enrollment and user-management mutations are high-impact. Do not test them against production.
4. A declared Retrofit method is not proof it is called by a repository/ViewModel or that the UI supports a complete flow. A screen is not proof of a working backend operation.
5. This pass did not run Gradle, install an APK, call QA, exercise API authorization, or inspect production records. No build/QA/production verification is claimed.

## Next work

- Inspect all Android domain repositories, ViewModels and Compose screens against the declarations above.
- Inspect all 24 web controller DTOs and service methods to record required fields, validation, state transitions and scope enforcement.
- Audit each of the 11 roles against every feature and action; distinguish role dashboard visibility from backend permission.
- Add missing mobile APIs and workflows in small, testable increments, beginning with high-value learner/faculty workflows and read-only admin views.
- Use isolated QA fixtures and role-specific test accounts for integration tests; no production writes.
