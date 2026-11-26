# Faculty Submission Board Crosswalk — Pass 11

**Date:** 2026-11-26  
**Web contract:** I-LEARN `GET /v1/tasks/:id/board`  
**Android branch:** `feat/live-school-api-premium-brown-ui`  
**Status:** Native read-only board implementation added in source; build and QA pending.

## Server contract verified

The web controller exposes `GET /v1/tasks/:id/board` with optional filters:
- `status=all|submitted|missing|late|ungraded`
- `section=unsubmitted`

The service loads the task in the active tenant and applies `resolveLoad(..., 'read')`:
- A task's assigned faculty member may view their own board.
- `SUPER_ADMIN` and `CAMPUS_ADMIN` may view boards for oversight.
- Other accounts cannot inspect another teacher's board.
- Important discovery limitation: the current `GET /v1/tasks` list and `GET /v1/tasks/loads` picker are scoped to `load.facultyId === caller.sub`; there is no campus-wide oversight task-discovery list in this controller. Although oversight roles may read a board when they have a valid task ID, this Android pass does not invent an admin-wide task list or task ID source.
- The board lists enrolled learners only and derives latest submission, missing/late/excused/graded state, score, percent and override metadata.
- It does not expose answer keys. The grading queue is a separate endpoint.

## Android implementation added

- Retrofit `GET v1/tasks/{id}/board`.
- Typed DTOs for task summary, class scope, counts and learner rows.
- Repository read method with role gate for student exclusion; server remains authoritative for task/load access.
- ViewModel board loading, refresh, close and error state.
- Faculty task cards open the submission board.
- Native board shows task/class/term, submitted/missing/ungraded/graded/late/excused counts, and a learner list with submission state and score.
- Read-only in this pass. No grading, override, bulk or gradebook mutation controls are exposed.

## Remaining task workflows

- Grading queue and per-submission grading (manual score, per-question points and feedback).
- Task question builder and options management.
- Edit, archive, unarchive, duplicate and guarded delete.
- Per-student accommodations and bulk actions.
- Gradebook preview/push, CSV export and analytics.
- Board filters and paging/search if supported by product requirements.

## QA plan (not run)

Use isolated QA with one teacher assigned to a load, a campus admin, a superadmin, and a separate teacher:
1. Assigned teacher opens a task board for their own load.
2. Assigned teacher attempts a task belonging to another teacher; expect server 403.
3. Campus admin and superadmin read an unrelated task board; expect oversight access.
4. Registrar/principal/dean can read only a board for a load assigned to their own user ID.
5. Students and parents cannot call the faculty board route.
6. Validate counts against known QA enrollment/submission fixtures and tenant isolation.
7. Confirm no answer keys or private grading fields are exposed by the board response.

**Safety:** No production task records were created, edited, graded, or published. No production data writes were performed.
