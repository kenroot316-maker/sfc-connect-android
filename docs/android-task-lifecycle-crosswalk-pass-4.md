# Academic Tasks Workflow Crosswalk — Pass 4

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main` — `apps/api/src/modules/tasks/tasks.controller.ts`, `tasks.service.ts`  
**Android source:** `feat/live-school-api-premium-brown-ui` — `TasksApi.kt`, `TasksRepositoryImpl.kt`, `TasksViewModel.kt`, `TasksScreen.kt`  
**Scope:** Static source trace. No API calls, QA writes, APK install, or production operations performed.

## Web task workflow and API surface

The web API exposes a substantially richer M17 task lifecycle than the Android implementation currently consumes.

### Teacher / task authoring routes

- `GET /v1/tasks/loads` — caller's own teaching-load picker.
- `GET /v1/tasks` — list/filter tasks by load, status and kind.
- `POST /v1/tasks` — create draft task.
- `GET /v1/tasks/:id` and `PATCH /v1/tasks/:id` — detail and edit.
- `DELETE /v1/tasks/:id` — guarded hard-delete for untouched drafts only.
- `POST /v1/tasks/:id/publish`, `archive`, `unarchive`, `duplicate`.
- Question builder: add/update/delete questions and options under `/v1/tasks/:id/questions...`.
- Board and export: `GET /v1/tasks/:id/board`, `GET /v1/tasks/:id/board.csv`.
- Grading: `GET /v1/tasks/:id/grading`, `POST /v1/tasks/:id/submissions/:submissionId/grade`.
- Learner accommodations: per-student override add/remove; bulk extend, excuse, record-paper and reminder actions.
- Gradebook bridge: preview `GET /v1/tasks/:id/push-preview`, then `POST /v1/tasks/:id/push-to-gradebook`.
- Analytics: `GET /v1/tasks/:id/analytics`.

### Learner routes

- `GET /v1/student/tasks` — learner's own to-do list.
- `GET /v1/student/tasks/:id` — learner-safe task projection (answer keys and teacher explanations stripped).
- `POST /v1/student/tasks/:id/start` — start or resume a server-timed attempt.
- `PATCH /v1/student/tasks/:id/autosave` — idempotent answer and text/file-work autosave.
- `POST /v1/student/tasks/:id/submit` — server-stamped submission and automatic grading where possible.
- `GET /v1/student/tasks/:id/submission` — learner's own attempts and feedback.

### Related learner/parent/oversight read

- `GET /v1/tasks/learner/:studentId` — parent, teacher or administrator read of one learner's work, subject to relationship/teaching/oversight checks.

## Web service authorization and integrity rules inspected

- The module uses JWT and tenant guards; every handler resolves tenant context through `requireTenantCampusId()` and database work runs in `withTenant(...)`.
- Task feature access is gated by campus feature flag `tasks`; online quiz operations additionally require `tasks.onlineQuizzes`; analytics requires `tasks.analytics`.
- Teacher authoring/grading authority is not granted merely by a static role list: `resolveLoad(..., 'author')` requires the caller's ID to match the load's `facultyId`. This means an administrator may author only if genuinely assigned to that load.
- Read-only oversight is granted to `SUPER_ADMIN` and `CAMPUS_ADMIN` for load boards; they do not gain write/grading rights on another teacher's load.
- Learners are resolved from the authenticated caller's own account, not a client-supplied student identity. Task access also requires current enrollment in the task's section and a published, available task.
- Parent learner-work reads require a guardian-child relationship. Faculty reads require an enrolled learner in a section the teacher actually handles. Oversight roles have campus-wide learner-work read access.
- The learner projection removes option answer keys and question explanations. The API never accepts a client submission timestamp; server time controls due-date and timed-attempt outcomes.
- Autosave/submit validate question ownership, selected options and campus-local media asset IDs. The service records audit events.
- Basic Ed task components are WW/PT/QA; College tasks feed FINAL only. Gradebook push uses the grading service and its lock/authorization rules.
- Task questions freeze after learners have answered; the service prevents editing question structure or submission mode in ways that would invalidate stored answers.

## Android implementation — updated 2026-11-26

The first Android source crosswalk above was accurate at the time of the initial pass, but learner-side implementation has since advanced.

Current learner implementation in the working branch:
- `TasksApi.kt` now declares list, learner detail, start/resume, autosave, submit and attempt-history operations.
- `TasksRepositoryImpl.kt` implements those operations for the authenticated `STUDENT` role, using bearer token and the server-returned campus context.
- `TasksViewModel.kt` handles detail loading, saved-answer restoration, answer state, revision-aware debounced autosave, flush-on-back, submit, server-time expiry, history and feedback. It does not queue sensitive work offline.
- `TasksScreen.kt` has clickable student task cards, learner-safe detail view, supported quiz/answer controls, explicit submit confirmation, server-expiry countdown, auto-submit request after the server-issued deadline, and attempt history.
- Task answer history must load successfully before editing or submitting is enabled. The backend's response projection omits answer keys and question explanations.
- The authenticated media pipeline now supports JPEG, PNG and WebP image attachments only (5 MB each). Android supports task-level FILE images and question-level FILE_UPLOAD images, links server asset IDs through autosave/submit, allows image removal, and enforces the DTO limits (20 task-level IDs, 10 per question). PDF and Office files remain unsupported by the backend and are not claimed as mobile supported.
- Faculty task UI remains a read-only list. No faculty task authoring, question builder, board, grading, override, bulk actions, gradebook bridge, CSV export or analytics has been added.
- No parent/teacher/oversight learner-task view has been added.
- No offline task edit/submission queue is present; this is intentional for timed/graded sensitive operations.

The server remains authoritative for learner identity, enrollment, eligibility, start/expiry time, submission acceptance, late penalties and grading. Client timers are for display and to request submission; they do not decide the result.

## Updated parity classification

| Workflow | Current Android status | Evidence / gap |
|---|---|---|
| Student task to-do list | Wired, QA pending | GET list, summary counts and clickable cards |
| Student task detail / safe quiz projection | Implemented in source, CI/QA pending | GET detail; answer key and explanation omitted by web service |
| Start/resume timed attempt | Implemented in source, CI/QA pending | Server-stamped start, attempt/resume |
| Answer editor | Implemented in source, CI/QA pending | Supported question types; FILE_UPLOAD uses image attachments only |
| Autosave | Implemented in source, CI/QA pending | Debounced, revision-aware save; flush-on-back |
| Submit / attempt history / feedback | Implemented in source, CI/QA pending | Explicit confirm, submit, history and result read |
| Timed auto-submit request | Implemented in source, CI/QA pending | Countdown from server expiry; server determines final outcome |
| Image attachment upload/removal | Implemented in source, CI/QA pending | Authenticated TASK_SUBMISSION JPEG/PNG/WebP only; max 5 MB |
| PDF/Office attachments | Not supported by backend | Must not be presented as supported in the native client |
| Faculty teaching-load picker | Implemented in source, CI/QA pending | GET own loads, server-owned campus context |
| Faculty task list | Partially wired | GET list, counts and cards only |
| Task authoring/edit/publish/archive/duplicate | Partially wired | Draft create and publish for non-quiz tasks; edit/archive/unarchive/duplicate remain absent |
| Quiz question/option builder | Not started | No native builder |
| Teacher board and CSV export | Not started | No board/export workflow |
| Manual grading and feedback | Not started | No task grading workflow |
| Student overrides and bulk actions | Not started | No native workflow |
| Gradebook push preview and commit | Not started | No native gradebook bridge |
| Task analytics | Not started | No native analytics |
| Parent/teacher/oversight learner task read | Not started | No native learner-progress view |

Detailed media constraints and QA test plan: `docs/android-media-coursework-attachment-crosswalk-pass-9.md`.


## Implementation sequence recommended

1. Build the read-only task detail endpoint and student-safe task detail screen first; ensure no answer-key fields are deserialized or shown to learners.
2. Implement learner attempt start/resume, local answer state, safe autosave and submit. Respect server expiry and server-side timing; never trust the device clock.
3. Implement attempt history and teacher feedback visibility.
4. Add faculty teaching-load picker, task detail, draft authoring/edit, publish/archive/duplicate and quiz question builder.
5. Add teacher board, grading queue/manual grading, per-student accommodations and bulk actions.
6. Add gradebook push preview first; require explicit confirmation for the push and honor grading locks. Add analytics and CSV export.
7. Verify each workflow against isolated QA with student, faculty, parent, Super Admin and Campus Admin fixtures as applicable. Include negative tests for cross-campus IDs, other teachers' loads, non-linked children, unpublished tasks, closed windows and unauthorized roles.

**No task workflow is QA verified or production verified by this static inspection.**
