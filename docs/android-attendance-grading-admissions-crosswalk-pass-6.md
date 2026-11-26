# Attendance, Grading, Admissions and Enrollment Crosswalk — Pass 6

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main` controllers and permission/service notes  
**Android source:** `feat/live-school-api-premium-brown-ui` Retrofit APIs, repositories, ViewModels and Compose screens  
**Scope:** Static source review. No API writes, QA operations, device install or production interaction was performed.

## 1. Attendance

### Web API surface

The web `AttendanceController` exposes:

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/v1/attendance/roster` | Class/homeroom roster for a date, including saved marks |
| POST | `/v1/attendance/mark` | Record or update attendance marks |
| GET | `/v1/attendance/summary` | Learner attendance summary |
| GET | `/v1/attendance/sf2` | DepEd SF2 reporting |
| GET | `/v1/attendance/sessions` | List class roll-call sessions |
| POST | `/v1/attendance/sessions` | Open a roll-call session |
| GET | `/v1/attendance/sessions/:id` | Read a session |
| PATCH | `/v1/attendance/sessions/:id/close` | Close a session |
| POST | `/v1/attendance/scan` | Scan learner into an open session |
| GET | `/v1/attendance/scans/recent` | Recent scan activity |
| GET | `/v1/attendance/scan-log` | Scan log |
| POST | `/v1/attendance/staff/scan` | Staff attendance scan |
| GET | `/v1/attendance/staff/me` | Own staff attendance |
| GET | `/v1/attendance/staff` | Campus-wide staff attendance oversight |

### Web authorization and scope

- `ATTENDANCE_READ`, `ATTENDANCE_WRITE` and `ATTENDANCE_SCAN` include `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, `FACULTY`.
- `ATTENDANCE_OVERSIGHT` is narrower: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`.
- Faculty attendance sheet/session operations are narrowed in service to their own assigned loads or advised section. The scanner operator path is deliberately broader than class ownership but excludes students and parents.
- `staff/me` is an authenticated self-service record. Campus-wide staff attendance is restricted to the oversight role set.
- All operations are tenant scoped.

### Android implementation

- `AttendanceApi.kt` declares only `GET /v1/attendance/roster` and `POST /v1/attendance/mark`.
- `AttendanceRepositoryImpl.kt` restricts both methods to `FACULTY`.
- `FacultyAttendanceViewModel.kt` loads the faculty member's own loads, selects a class, reads today's Manila-date roster, allows status changes and sends an explicit attendance save.
- `FacultyAttendanceScreen.kt` provides the roll-call UI and save confirmation.

**Parity:** Partially wired faculty classroom roll-call. Summary, SF2, sessions, session closure, scanning, scan history, staff attendance and leadership oversight are not wired in the inspected Android branch. Non-faculty attendance dashboards are absent.

## 2. Grading

### Web API surface

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/v1/grading/sheet` | Gradebook sheet |
| POST | `/v1/grading/scores` | Batch score entry |
| POST | `/v1/grading/finalize` | Compute/finalize grade results |
| POST | `/v1/grading/lock` | Lock class record/term |
| POST | `/v1/grading/unlock` | Break-glass unlock |
| POST | `/v1/grading/review/reviewed` | Record leadership/registrar review |
| GET | `/v1/grading/reviews` | Review queue |
| POST | `/v1/grading/unlock-requests` | Teacher unlock request |
| GET | `/v1/grading/unlock-requests` | List unlock requests |
| POST | `/v1/grading/unlock-requests/:id/decide` | Approve/reject unlock request |
| GET | `/v1/grading/subject-groups` | Grade subject-group metadata |

### Web authorization and scope

- `GRADE_READ`: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, `FACULTY`.
- `GRADE_WRITE`: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `FACULTY`.
- `GRADE_APPROVE`: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`.
- Direct break-glass unlock: `SUPER_ADMIN` and `CAMPUS_ADMIN` only; audited.
- Faculty is narrowed to own loads in the service. Writes respect the locked-term state.
- Governance state machine: draft → finalized → reviewed → locked. Ordinary reopening uses an approved unlock request; break-glass unlock is a separate audited operation.

### Android implementation

- `GradingApi.kt` declares only GET sheet, POST scores and POST finalize.
- `GradingRepositoryImpl.kt` and `FacultyGradebookViewModel.kt` allow read to the six GRADE_READ roles, and write/finalize only to `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `FACULTY`. Principal and Dean are read-only in the client, matching the web role sets.
- Faculty load selection requests own loads. The UI validates changed numeric score cells and refuses local edits when the returned sheet is locked.
- `FacultyGradebookScreen.kt` shows the grade sheet, score entry, save and finalize controls, plus visible record/review metadata when included in the response.

**Parity:** Partially wired gradebook read/score save/finalize. Review queue/actions, term lock, unlock requests/decisions, break-glass unlock and subject-group metadata are absent. Do not expose governance writes until the server state machine, approval authority and audit trail are represented in the native UI.

## 3. Admissions and registrar

### Web API surface

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/v1/admissions/windows` | Intake windows and campus application code |
| GET | `/v1/admissions/applications` | Filtered application queue |
| GET | `/v1/admissions/applications/:id` | Application detail/checklist |
| POST | `/v1/admissions/applications/:id/decision` | Accept/decline/defer decision |
| POST | `/v1/admissions/applications/:id/reopen` | Reopen application |
| POST | `/v1/admissions/campus-code/rotate` | Rotate applicant-facing campus code |
| GET | `/v1/admissions/windows/:windowId/requirements` | Read checklist configuration |
| POST | `/v1/admissions/windows/:windowId/requirements` | Create requirement |
| PATCH | `/v1/admissions/requirements/:id` | Update requirement |
| DELETE | `/v1/admissions/requirements/:id` | Delete requirement |
| POST | `/v1/admissions/applications/:id/documents/:documentId/status` | Mark document received/rejected/waived |

### Web authorization

- `ADMISSIONS_READ`: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`.
- `ADMISSIONS_WRITE`: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`. Principal and Dean are intentionally read-only.
- The public applicant application/draft/document workflow is a separate API/controller surface and should not be conflated with the registrar decision desk.

### Android implementation

- `AdmissionsAdminApi.kt` declares only GET windows, application list, application detail and requirements.
- `AdmissionAdminRepositoryImpl.kt` restricts desk reads to the five ADMISSIONS_READ roles.
- `AdmissionAdminScreen.kt` presents the application review/read view. No decision/reopen, campus-code, checklist CRUD or document verdict API is present in this admin repository.
- Applicant intake has its own mobile API and UI; it is a distinct workflow.

**Parity:** Registrar desk is read-only and partial. Decision/provisioning and checklist/document operations are absent. The separate applicant intake path must be audited against web public DTOs, file upload transport and final submission requirements before it can be called QA verified.

## 4. Student records and enrollment

### Web API surface

- Student directory: `GET /v1/students`; create learner record: `POST /v1/students`.
- Enrollment reads: list enrollment rows, learner directory, learner 360° detail, candidates, SF1 and SF1 CSV.
- Enrollment writes: `POST /v1/enrollment`, `POST /v1/enrollment/batch`, `PATCH /v1/enrollment/:id` (enrollment/section movement).

### Web authorization

- Student directory read includes `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`, `FACULTY`, `ACCOUNTING`; create is `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`.
- Enrollment read is `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`; write is `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`.
- Tenant/relationship rules and enrollment state constraints remain enforced by the service.

### Android implementation

- The student portal is a learner's own read projection (profile, schedule, grades, attendance, finance); it is not the registrar's SIS directory or 360° learner record.
- Parent portal provides linked-child list/detail only.
- No Android API/repository/ViewModel/route for student directory administration, registrar learner records, enrollment list/detail/candidate views, batch enrollment, transfer-section or SF1 export was found in the inspected PR branch.

**Parity:** Student/parent self-service read slices only. Registrar SIS and enrollment workflows are absent.

## 5. Implementation priorities

1. Add separate faculty attendance sessions and scanning only after scanner roles, device identity, idempotency, and campus scoping are specified; do not reuse the simple roll-call UI as a scanner.
2. Build grade governance as distinct role-specific screens: Principal/Dean/Registrar review queue and decisions; teacher unlock requests; Super Admin/Campus Admin audited break-glass only.
3. Complete admissions registrar actions with confirmation and server-state reconciliation; preserve the separation between public applicant actions and staff decision controls.
4. Add SIS/enrollment workspaces for the permitted registrar/leadership/admin roles. Keep the student portal's self-only data scope distinct.
5. For JHS/SHS/College, verify component rules, term setup, marks, report forms and enrollment transitions against isolated QA fixtures.
6. Run positive and negative role/scope tests: non-own teacher load, out-of-campus enrollment, learner not linked to guardian, locked term, Principal/Dean attempting grade entry, and leadership attempting admissions decision.

**No workflow in this pass is QA verified or production verified.**
