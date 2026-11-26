# Faculty Grading Queue Crosswalk — Pass 12

**Date:** 2026-11-26  
**Web contract:** `GET /v1/tasks/:id/grading`  
**Android branch:** `feat/live-school-api-premium-brown-ui`  
**Status:** Read-only queue source implementation added; CI is queued and QA has not been run.

## Server contract

The web TasksController exposes a grading queue read endpoint. TasksService:
- Loads the task in the active tenant.
- Uses `resolveLoad(..., 'read')`: assigned faculty may read their own class; `SUPER_ADMIN` and `CAMPUS_ADMIN` have oversight read access.
- Returns questions, question points and options, submission rows, learner names, status, lateness, auto score, manual points, text response, task attachment IDs and answer values.
- The answer key is included in this teacher-authorized response. The native queue does not display the `isCorrect` flags in this pass.
- Human grading is a distinct write endpoint and uses `loadOf(...)` author ownership; oversight read access does not grant permission to grade another teacher's work.

## Android implementation

- Added typed response DTOs for task, questions/options, queue items and answer payloads.
- Added Retrofit `GET v1/tasks/{id}/grading`.
- Added repository read operation with client role gate; server remains authoritative.
- Added ViewModel loading, error, refresh and back-navigation state.
- Added a read-only queue reachable from the class submission board.
- Queue shows learner name, attempt/status, lateness, auto-score/manual points, written response, and selected answer text resolved to option labels.
- File uploads are indicated by count only in this pass; no file retrieval/viewer has been added.
- No score entry, feedback entry, grade/return action or write operation is exposed.

## Remaining grading parity

- Manual total score and per-question awarded points.
- Per-question and overall feedback.
- Return-for-revision versus final grade status.
- Late penalty review and final applied score display.
- Rubric scoring.
- Concurrency/state checks and audit log verification.
- Role ownership tests and student-side grade/feedback visibility.

## QA plan (not run)

1. Assigned teacher can read queue for own task.
2. Another teacher cannot read that queue.
3. Campus Admin/Super Admin can read for oversight but cannot grade a load they do not own.
4. Principal/Dean/Registrar read only their own assigned teaching load.
5. Verify text, options, numeric and file answer rendering against isolated QA records.
6. Confirm answer keys are never exposed in learner endpoints/screens.
7. Verify no production submissions or grades are changed.

**Safety:** This pass adds read-only mobile access. No production grading, task submission, student record, or gradebook mutation was performed.
