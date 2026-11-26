# Faculty task grading entry — parity crosswalk pass 13

## Delivered in the Android source

- Added the authenticated mobile request for `POST /v1/tasks/:id/submissions/:submissionId/grade`.
- Added request/response DTOs matching the I-LEARN API fields: total score, optional general feedback, and the wire property `return`.
- Added repository and ViewModel handling for an explicit teacher-initiated grade save.
- Added final-score validation in the app (finite number, zero or greater, no greater than the task maximum).
- Added a per-submission grading form with optional learner feedback and a separate “Return grade to learner now” choice.
- The app refreshes the grading queue after a successful grade and reports whether the grade was returned or saved internally.
- Fixed missing imports for `FacultyTaskBoardDto` and `FacultyTaskGradingQueueDto` in `TasksRepository.kt`, which were the direct cause of the Kotlin compile errors in CI run 507.

## Permission and safety boundary

The backend grade handler calls `loadOf(tx, caller, task.sectionSubjectId)` before writing. That enforces the caller's assigned teaching-load ownership; merely having a Super Admin, Campus Admin, Registrar, Principal or Dean role does not grant grade-writing access to another teacher's load. Those roles may have read-only oversight access to a grading queue. The Android role check is only a first gate; the backend remains authoritative.

The backend applies late penalties when it saves the grade. The app does not calculate or apply a second penalty.

## Deliberate limits in this pass

- This mobile form records the final total score and overall feedback. Per-question mark entry and per-question feedback are not yet exposed in the Android UI, even though the web API supports them.
- Submitted file attachments are still represented by their counts in the task queue; this pass does not add an attachment preview/download workflow.
- No grade is written until a teacher explicitly presses Save.
- No production grading, task mutation, payment, admission decision, election action, or database migration was performed during this code change.

## Verification status

The source change is committed to the feature branch. The next self-hosted Android CI run must confirm both QA and Live compile/tests and produce APK artifacts. Controlled QA API tests are still required for: assigned teacher allowed; unrelated teacher denied; oversight role read-only on another teacher's task; and student/parent denied. Do not treat compilation or a successful API health check as verification of these permission cases.
