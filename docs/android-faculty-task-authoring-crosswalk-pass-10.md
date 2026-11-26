# Faculty Task Authoring Crosswalk — Pass 10

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main`, M17 TasksController and TasksService  
**Android source:** `feat/live-school-api-premium-brown-ui`, TasksApi/DTO/repository/ViewModel/Compose screen and role service catalog  
**Scope:** Static source crosswalk and native implementation. Latest matching CI is still running; no QA task has been created or published and no production task was changed.

## 1. Server contract and ownership

The server provides `GET /v1/tasks/loads`, `POST /v1/tasks`, `GET /v1/tasks`, task detail/edit, publish/archive/unarchive/duplicate, question builder, board, grading, learner overrides, bulk actions, gradebook bridge and analytics.

Important service rules:
- The task load picker returns only SectionSubject rows where `facultyId === caller.sub`.
- Create/edit/publish/grading use `resolveLoad(..., 'author')`, which checks exact teaching-load ownership; route metadata does not substitute for it.
- Task creation returns a DRAFT. Publish is a separate state transition.
- Basic Education (JHS/SHS) tasks must feed WW/PT/QA. College tasks must feed FINAL only.
- A QUIZ needs at least one question before it can be published. ONLINE submission mode also requires question content.
- Campus feature flag `tasks` gates the module. Online quizzes have a separate `tasks.onlineQuizzes` gate.
- Task writes are audit logged. Tenant scoping is enforced by the controller and `withTenant` service transaction.

The task service deliberately permits a principal, dean, registrar or administrator who is actually assigned as the faculty owner of a specific load to manage that load. This does not grant access to other teachers' loads or a generic campus-wide task authoring right.

## 2. Native implementation added

### API and repository
- `GET /v1/tasks/loads` — caller's own teaching loads.
- `POST /v1/tasks` — create task draft.
- `POST /v1/tasks/:id/publish` — publish a draft.
- Repository sends the bearer token and server-issued campus context. The server remains authoritative for load ownership and feature flags.

### Role/service visibility
The task centre is now available to Student and to Faculty plus relevant school leadership roles that may own a teaching load: `FACULTY`, `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`, `PRINCIPAL`, `DEAN`. Student remains on the learner-facing route. The service returns no faculty loads for an account without an assigned teaching load.

### Draft form
The native form supports:
- Assigned teaching-load picker (subject, section and term).
- Task kinds: Assignment, Activity and Project.
- Title (1–200 characters) and instructions (up to 8,000 characters).
- Submission mode: TEXT, FILE, PAPER or NONE.
- Component options adapt to the selected load: WW/PT/QA for Basic Ed; FINAL for College.
- Maximum score validation (greater than zero and no more than 10,000).
- The web API's optional due/availability dates are not yet exposed in this form.
- Quiz and ONLINE authoring are deliberately excluded until the native question builder exists.

### Publish
- Draft cards expose a separate Review & Publish action.
- A confirmation explains that eligible learners will see the task after server acceptance.
- Quiz/ONLINE tasks are blocked from native publish because the question builder is not implemented.
- Other server-side validations and task state transitions remain authoritative.

## 3. Current parity matrix

| Faculty task workflow | Android status | Remaining work |
|---|---|---|
| Own teaching-load picker | Implemented in source; CI pending | QA ownership and empty-load tests |
| Task list and counters | Partially wired | Filters by status/kind/load and full task detail |
| Create Assignment/Activity/Project draft | Implemented in source; CI pending | Due dates, availability window, late policy and advanced settings |
| Choose Basic Ed / College component | Implemented in source | QA JHS/SHS/College component validation |
| Publish non-quiz draft | Implemented in source; CI pending | Confirm state transitions and student visibility in QA |
| Edit task | Not started | PATCH form and server-state reconciliation |
| Archive/unarchive/duplicate/delete guarded draft | Not started | Native lifecycle controls |
| Quiz / ONLINE question builder | Not started | Types/options/answer keys/rubrics, freeze-after-answer rules |
| Teacher board and CSV export | Not started | GET board and authorized export |
| Grading queue/manual grading | Not started | Submission review, score/feedback and server constraints |
| Per-student overrides | Not started | Extend deadline, excuse and other scoped overrides |
| Bulk actions | Not started | Atomic bulk extension/excuse/record-paper/remind flows |
| Gradebook preview/push | Not started | Preview, confirmation and grading lock handling |
| Analytics | Not started | Feature-gated analytics UI |

## 4. QA plan (not run)

Use isolated QA only:
1. Student/faculty account with no assigned load: expect empty picker and no create capability.
2. Faculty assigned one load: create assignment, activity and project drafts.
3. Attempt another teacher's load ID: API must reject even if the UI request is manipulated.
4. Basic Ed load: WW/PT/QA accepted; FINAL rejected.
5. College load: FINAL accepted; WW/PT/QA rejected.
6. Feature flag disabled: reads and writes must be rejected by server.
7. Publish valid TEXT and FILE drafts and confirm only eligible enrolled learners can see them.
8. Quiz/ONLINE draft: native app must not publish without question builder; server must independently reject incomplete content.
9. Check audit log entries and tenant separation.

**Status:** Source implementation added; CI and isolated QA verification pending. No production task was created or published.
