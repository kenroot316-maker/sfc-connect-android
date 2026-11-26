# Web-to-Android Role × Feature Parity Matrix — Pass 5

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main`  
**Android source:** `feat/live-school-api-premium-brown-ui`  
**Method:** Static source crosswalk of the canonical 11 roles, web permission matrix/controllers and Android navigation, Retrofit APIs, repositories, ViewModels and Compose screens. This is not runtime, QA or production verification.

## Status rules

- **Wired, incomplete** means a portion of the web workflow has a native API/repository/ViewModel/screen path, but the full web workflow is missing.
- **Read-only** means mobile only has read operations for that domain.
- **Partial writes** means at least one mutation exists, but important lifecycle/state/review operations are missing.
- **Absent** means no dedicated Android route/API/repository family was found in the inspected PR branch files.
- **UI exposure is not authorization.** The server remains authoritative; mobile role predicates must only narrow presentation, never grant access.

## 1. Shared mobile shell and current feature inventory

The current native navigation contains Home, Services, Inbox, Profile, Student workspace, Faculty workspace, Parent workspace, Academic catalogue, Elections, Election Administration, Admissions Administration, Tasks, Attendance, Gradebook and Excuses.

Shared mobile functionality:
- Login and current-user session restore are wired to the selected QA/Live product flavor.
- Token storage uses AES-GCM with a key held by Android Keystore.
- Profile page displays account identity and role; profile editing/password-change is not represented in the inspected route.
- Inbox covers announcements/notifications and read-state actions; direct real-time peer-to-peer chat is absent.
- Offline snapshots are read-only and do not queue school transactions.

Role predicates found in Android source:
- Academic catalogue read visibility: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, `FACULTY`.
- Admissions desk read visibility: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`.
- Gradebook read visibility includes those six roles; score-write/finalize in mobile is limited to `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `FACULTY`.
- Excuse review visibility: `FACULTY`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, `CAMPUS_ADMIN`, `SUPER_ADMIN`; parent submission is implemented for `PARENT`.
- Attendance repository is restricted to `FACULTY`.
- Tasks feed repository is restricted to `STUDENT` and `FACULTY`.

## 2. Role-by-role parity matrix

| Canonical role | Web capabilities evidenced in permission matrix | Current Android coverage | Highest-priority gaps |
|---|---|---|---|
| `SUPER_ADMIN` | Network-wide governance; organization/campus/feature-flag administration; network dashboard; user and account administration; audit; academic, admissions, finance, faith, gradebook and oversight operations according to module rules | Shared inbox/profile; academic catalogue; admissions read view; gradebook write-capable slice; excuse review; election administration route is exposed through generic Administration destination | Network dashboard, organizations/campuses, feature flags, user directory/create/update/password reset, audit feed/export, finance office, faith formation, SIS/enrollment, gradebook review/lock/unlock governance, full admissions decision/config |
| `CAMPUS_ADMIN` | Campus-scoped governance; own-campus user administration; campus detail; finance and faith operations; audit; academic setup; admission operations; gradebook and oversight; tasks oversight/read only for loads not personally taught | Shared inbox/profile; academic catalogue; admissions read view; gradebook write-capable slice; excuse review; election administration route via generic Administration destination | Own-campus admin dashboard/settings, campus users/role assignment, finance/cashier, faith formation, audit/export, SIS/enrollment, admissions decisions/config, academic setup writes, class-record reviews/locks, tasks oversight |
| `REGISTRAR` | Admissions read/write and decisions/configuration; student records and enrollment movement; academic setup; grading write/finalize and governance; audit/reporting access varies by module | Academic catalogue; admissions windows/applications/detail/requirements read-only; gradebook score entry/finalize; excuse review; shared inbox | Admissions decisions/reopen/document verdicts/requirements management, student records/SIS, enrollment/batch enrollment/transfers, approval queue/reports, SF forms/CSV, grade review/lock/unlock-request workflow |
| `PRINCIPAL` | Basic-Ed academic leadership; academic and admissions reads; gradebook/review queue and review decisions; attendance oversight/staff attendance; audit; excuse review; SF reports | Academic catalogue; admissions read view; gradebook read-only mode; excuse review; shared inbox | Class-record review queue/approve, attendance oversight/reports/staff attendance, SF report exports, student/enrollment views, admin announcements/class suspension, task oversight and school-wide leadership dashboard |
| `DEAN` | College academic leadership; academic/admissions reads; gradebook/review queue and review decisions; attendance oversight/staff attendance; excuse review; SF report access according to current matrix | Academic catalogue; admissions read view; gradebook read-only mode; excuse review; shared inbox | College-level dashboards, class-record review queue/approve, attendance oversight/staff attendance, enrollment/learner records, report exports, task oversight and dean workflows |
| `FACULTY` | Own-load academics; own-section attendance; own-load grading subject to locks; task authoring/grading for loads where caller is assigned; student information read scope; excuse review; own staff attendance; announcements; eligible election operations only where backend eligibility permits | Faculty workspace; own academic catalogue/loads; attendance roster + mark; gradebook read/write/finalize; task feed only; excuse review; voter API; shared inbox | Full task lifecycle (author/edit/publish/questions/board/grading/overrides/push-to-gradebook); attendance sessions/close/scan/history/SF2; grade review/unlock-request; student detail and teacher announcements; faculty self-attendance |
| `STUDENT` | Own learner portal; own profile/schedule/grades/attendance/finance; own enrollment context; eligible voting; own task detail/start/autosave/submit/attempt history; own payment self-service | Student workspace reads profile, schedule, grades, attendance, finance; task list only; elections voter list/ballot/cast/verify; shared inbox | Task detail/quiz/attempt/answers/autosave/submit/history/feedback; own payment initiation/confirmation; faith formation where enabled; profile edits; learner files/media and richer portal services |
| `PARENT` | Own linked children and child detail; own-child task progress where permitted; own payment self-service; announcements; excuse submission and own status; eligible voting only when backend allows | Children/child detail; excuse letter submit/status; elections route; shared inbox | Parent task progress screen, child grades/attendance/schedule/finance breadth, payment create/confirm/history/receipts, parent announcements surface, child documents and other family workflows |
| `ACCOUNTING` | Finance office overview, fee-item CRUD, assessments/bulk assessment, payment recording/confirmation/refund/void/receipt, collections and aging reports; student selector/records read for finance | No dedicated finance-office route, API/repository/ViewModel or Compose screen found in inspected PR navigation/files | Entire cashier/finance office, fee management, assessment and bulk preview, payment/receipt/confirmation/refund/void, collection/aging reports and export |
| `FFC` | Faith formation overview, sacrament records, events and attendance, service logs/review and reports; subject to campus Faith Formation feature flag | No dedicated Faith Formation route, API/repository/ViewModel or screen found | Entire Faith Formation workspace, sacrament/event/service log workflows, attendance and reports; honor campus feature flag and sensitive-data scope |
| `HR_OFFICER` | Network people operations; network dashboard; user directory and password reset (with special protection for network-level accounts); campus detail; audit/export; staff attendance oversight/self service | No dedicated HR/network/user-admin/audit route, API/repository/ViewModel or screen found | HR and staff directory/workflows, network dashboard, safe account/password management, audit feed/export, cross-campus staff attendance, campus detail |

## 3. Domain-level findings and important role mismatches to prevent

### Academic and admissions

- The current academic mobile API is read-only: years, sections, subjects, faculty and teaching loads.
- The web supports academic year/term/section/subject setup, teaching-load writes and academic announcements; none of those writes are represented in the current mobile academic API.
- Admissions applicant intake is a separate public workflow. Registrar mobile integration is read-only: windows, applications, detail and requirements. Web registrar routes also support decisions/reopen, campus-code rotation, checklist configuration and document verdicts; these are absent in the inspected mobile admin API.

### Attendance and grading

- Mobile attendance currently supports faculty own-load roster read and mark. Web attendance includes class sessions, close, scan, reports, staff attendance and oversight operations. Do not treat the current faculty roll-call screen as full attendance parity.
- Mobile gradebook supports sheet read, score writes and finalize. Its repository/ViewModel deliberately gates writes to `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `FACULTY`; `PRINCIPAL` and `DEAN` are read-only. This matches the inspected web permission matrix at route-role level.
- The web grading state machine includes review, lock and unlock governance. Mobile does not yet represent that workflow. Faculty score writes remain own-load and locked-term constrained on the server.

### Tasks and learner/parent portals

- The Tasks module is only partially wired: student/faculty list GETs and list UI are present. The full M17 crosswalk is in `docs/android-task-lifecycle-crosswalk-pass-4.md`.
- Parent portal mobile API currently exposes only children and child detail. Parent finance/payment routes and parent task-progress reads are absent from the inspected parent API.
- Student portal finance is read-only. The web has separate student/parent payment self-service POST endpoints; those are not declared in the Android student/parent APIs.

### Finance, faith, HR and governance

- Web Finance roles are `ACCOUNTING`, `SUPER_ADMIN`, `CAMPUS_ADMIN`; the Android project has no finance-office feature family.
- Web Faith Formation roles are `FFC`, `SUPER_ADMIN`, `CAMPUS_ADMIN`, and the module is campus-feature-gated; the Android project has no Faith Formation feature family.
- Web Network dashboard is `SUPER_ADMIN` and `HR_OFFICER`; user administration and audit controls are also largely network/HR/admin scoped. No matching Android feature family was found in the inspected tree.
- Current generic Administration destination and Election Commission service must not be presented as a substitute for these separate role workspaces.

### Communication, profile and identity

- The Android Inbox is announcements/notifications and read-state management, not private messaging. Admin-configurable who-can-message-whom rules and real-time chat remain future work.
- Android Profile currently shows identity and sign-out; edit profile and self-service password changes are not wired in the inspected screen/API.
- Authentication uses the server-issued role and campus ID; local role checks are only navigation safeguards. Continue to reject unknown roles and rely on API permissions for every operation.

## 4. Recommended build order after audit

1. Finish role route and permission mapping, including dynamic pages, actions and DTO/service rules.
2. Close student and faculty Tasks lifecycle gaps, because the web already has the complete endpoint/service lifecycle and the current mobile screen is only a list.
3. Finish faculty attendance and grading lifecycle gaps; add governance and oversight screens for Principal/Dean/Registrar/Admin as permitted.
4. Complete admissions registrar decision/configuration, then SIS/enrollment and parent self-service payments.
5. Add distinct Accounting, FFC, HR Officer and network/campus administration workspaces with strict role/data-scope gates.
6. Add audit, reports, staff attendance, media/file, profile edit and push-notification workflows.
7. Verify all supported routes against isolated QA accounts and include negative permission tests across campus, teaching-load ownership, guardian relationship, enrollment status and feature flags.

## 5. Evidence sources inspected

### Web I-LEARN
- `packages/shared/src/roles.ts` — canonical role keys and labels.
- `docs/PERMISSION-MATRIX.md` — current route-level and service-level permission matrix; code remains authoritative when documentation differs.
- `apps/api/src/modules/finance/finance.controller.ts` — finance route inventory and `FINANCE_ROLES`.
- `apps/api/src/modules/faith/faith.controller.ts` — Faith Formation routes and `FAITH_ROLES`.
- `apps/api/src/modules/tenancy/tenancy.controller.ts`, `network/network.controller.ts`, `users/users.controller.ts`, `audit/audit.controller.ts` — tenancy, network dashboard, user and audit gates.
- `apps/api/src/modules/tasks/tasks.controller.ts` and `tasks.service.ts` — M17 teacher/learner workflows and ownership/feature/data-scope controls.

### Android SFC Connect
- `app/build.gradle.kts`, `MainActivity.kt`, `ApiClientFactory.kt`, `AuthApi.kt`, `AuthRepositoryImpl.kt`, `SignInViewModel.kt`, `SessionViewModel.kt` — product flavor and authentication/session flow.
- `ui/home/RoleHomeScreen.kt`, `ui/home/RoleWorkspaceRepositories.kt` — mobile destinations, role service catalog and repository composition.
- `AcademicRepositoryImpl.kt`, `AdmissionAdminRepositoryImpl.kt`, `AttendanceRepositoryImpl.kt`, `GradingRepositoryImpl.kt`, `ExcusesRepositoryImpl.kt`, `TasksRepositoryImpl.kt`, `StudentPortalRepositoryImpl.kt`, `ParentPortalRepositoryImpl.kt` — current client API and role gates.
- Related Retrofit APIs, ViewModels and Compose screens under `ui/{academic,admissions,attendance,communication,elections,excuses,faculty,grading,parent,student,tasks}`.

**This matrix is a static audit artifact. It does not certify every feature as implemented, tested, QA verified or production verified.**


## 2026-11-26 implementation update — M17 task workflows

The Android branch now has learner task detail/start/autosave/submit/history and image-only task attachments in source. It also adds a first faculty/leadership authoring slice:
- The task service catalog now exposes Task Centre to `FACULTY`, `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, but the API returns only tasks/loads owned by the authenticated user's assigned teaching loads.
- Non-quiz draft creation is supported for Assignment, Activity and Project.
- Component choices are constrained in the UI to WW/PT/QA for Basic Ed and FINAL for College; the backend enforces the same rules.
- Draft publishing is a separate confirmed server operation. Quiz/ONLINE publish is blocked in the app until the question builder exists.
- Still missing: task edit, archive/unarchive/duplicate, question builder, board/CSV, grading queue/manual grading, accommodations/bulk, gradebook push and analytics.

This is implementation status only. Latest matching CI and isolated QA role/tenant tests remain pending; no task was created or published in production.
