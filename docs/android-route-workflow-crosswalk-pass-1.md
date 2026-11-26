# Android Route-to-Workflow Crosswalk — Inspection Pass 1

**Target branch:** `feat/live-school-api-premium-brown-ui`  
**Web source:** `kenroot316-maker/i-learn` `main`  
**Status:** Partial source inspection. This file records only Android files actually opened in this pass.

## Confirmed Tasks implementation slice

Inspected files:
- `data/remote/tasks/TasksApi.kt`
- `domain/repository/TasksRepository.kt`
- `data/repository/TasksRepositoryImpl.kt`
- `ui/tasks/TasksViewModel.kt`
- `ui/tasks/TasksScreen.kt`

| Web operation | Android implementation found | Status |
|---|---|---|
| GET `/v1/student/tasks` | Retrofit `TasksApi.studentTasks`; repository role-checks STUDENT; ViewModel loads feed; Compose screen renders list and counts | **Partially wired** — read/list only; no QA evidence in this inspection |
| GET `/v1/tasks` | Retrofit `TasksApi.facultyTasks`; repository role-checks FACULTY; ViewModel loads feed; Compose screen renders list and counts | **Partially wired** — read/list only; no QA evidence in this inspection |
| GET `/v1/tasks/loads` | No matching method found in inspected TasksApi | **Not mapped** |
| GET `/v1/tasks/learner/:studentId` | No matching method found in inspected TasksApi | **Not mapped** |
| GET `/v1/tasks/:id` | No matching method found in inspected TasksApi | **Not mapped** |
| Faculty task create/update/delete/publish/archive/duplicate | No matching methods found in inspected TasksApi/repository | **Not mapped** |
| Faculty board, CSV, grading queue, grade submission, overrides, bulk operations, question/option management, analytics, gradebook push | No matching methods found in inspected TasksApi/repository | **Not mapped** |
| Student task detail/start/autosave/submit/submission | No matching methods found in inspected TasksApi/repository | **Not mapped** |

Important nuance: the current Tasks repository requires a nonblank `campusId` and sends it as `x-tenant-id`. The integration contract must be checked against the server's tenant-context middleware before treating this client header as authoritative. The backend remains the authorization boundary; a client role check is not security.

## Authentication contract — source documentation cross-check

Inspected `docs/api-integration.md` in the Android branch. It documents:
- `POST /v1/auth/login`, `GET /v1/auth/me`, and `PATCH /v1/auth/password`.
- 12-hour JWT lifetime; no refresh-token or remote logout endpoint in the inspected controller.
- Local sign-out only; session expiry should clear local state and require sign-in.
- Keystore AES-GCM token storage and separate QA/Live API origins are documented.
- The document says the sign-in composition root currently injects no repository and explicitly disables sign-in, while other later notes describe QA/Live variants. This is a documentation consistency item requiring source/config inspection; do not assume production sign-in is enabled or verified.

## High-priority parity gaps confirmed by this pass

1. **Tasks lifecycle:** list feeds exist, but task detail, learner attempt, autosave, submit, teacher grading, question authoring, and gradebook bridge are not represented in the inspected API/repository/ViewModel files.
2. **All other domains:** no status is assigned here because their Android files were not inspected in this pass. Existing module screens or DTOs must be individually verified before status claims.
3. **QA evidence:** this inspection did not execute an Android build, emulator test, or QA API workflow. No QA-verified status is assigned.

## Next inspection

- Inspect Android navigation, role dashboards, and every domain API/repository/ViewModel/screen.
- Inspect the remaining web DTO and service implementations for the route groups in `api-endpoint-parity-matrix.md`.
- Reconcile QA and Live build configuration, composition-root dependency injection, tenant header derivation, and session-expiry handling.
- Add workflow-level QA tests only against isolated QA fixtures; never test vote/payment/grade/admissions/enrollment/admin writes against production.
