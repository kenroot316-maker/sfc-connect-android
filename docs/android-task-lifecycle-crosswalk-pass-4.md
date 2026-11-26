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

## Android implementation inspected

- `TasksApi.kt` declares only:
  - `GET /v1/student/tasks`
  - `GET /v1/tasks`
- `TasksRepositoryImpl.kt` calls only those two list methods. It checks local role string (STUDENT/FACULTY), reads the encrypted bearer token and sends `x-tenant-id` from the server-returned authenticated user's campus ID.
- `TasksViewModel.kt` loads one student feed or one faculty feed. It does not expose task detail, authoring, question builder, board, grading, override, bulk, export, analytics, autosave, submit, attempts or gradebook push operations.
- `TasksScreen.kt` shows counters and task cards, but the inspected student/faculty task cards have no click action and there is no task-detail route in the current app navigation. A learner therefore cannot open an assignment/quiz to work on it from this screen.
- The faculty task centre is a read-only list, not a task-authoring or grading workflow. The UI has a refresh action only.
- No offline task editing/submission queue is present; this is appropriate for sensitive timed/graded operations unless a carefully designed safe offline protocol is separately approved.

## Parity classification

| Workflow | Current Android status | Evidence / gap |
|---|---|---|
| Student task to-do list | Partially wired | GET list, summary counts and cards present; no card navigation |
| Student task detail / safe quiz projection | Not started | No API method, repository method, ViewModel state or screen |
| Start/resume timed attempt | Not started | No POST start method or attempt UI |
| Answer editor / autosave | Not started | No PATCH autosave or local draft interaction |
| Submit / attempt history / feedback | Not started | No submit or submission-history API/UI |
| Faculty teaching-load picker | Not started | No GET loads method or picker UI |
| Faculty task list | Partially wired | GET list, counts and cards; no detail navigation |
| Task authoring/edit/publish/archive/duplicate | Not started | No API or UI workflow |
| Quiz question/option builder | Not started | No API or UI workflow |
| Teacher board and CSV export | Not started | No API or UI workflow |
| Manual grading and feedback | Not started | No API or UI workflow |
| Student overrides and bulk actions | Not started | No API or UI workflow |
| Gradebook push preview and commit | Not started | No API or UI workflow |
| Task analytics | Not started | No API or UI workflow |
| Parent/teacher/oversight learner task read | Not started | No API or UI workflow |

## Implementation sequence recommended

1. Build the read-only task detail endpoint and student-safe task detail screen first; ensure no answer-key fields are deserialized or shown to learners.
2. Implement learner attempt start/resume, local answer state, safe autosave and submit. Respect server expiry and server-side timing; never trust the device clock.
3. Implement attempt history and teacher feedback visibility.
4. Add faculty teaching-load picker, task detail, draft authoring/edit, publish/archive/duplicate and quiz question builder.
5. Add teacher board, grading queue/manual grading, per-student accommodations and bulk actions.
6. Add gradebook push preview first; require explicit confirmation for the push and honor grading locks. Add analytics and CSV export.
7. Verify each workflow against isolated QA with student, faculty, parent, Super Admin and Campus Admin fixtures as applicable. Include negative tests for cross-campus IDs, other teachers' loads, non-linked children, unpublished tasks, closed windows and unauthorized roles.

**No task workflow is QA verified or production verified by this static inspection.**
