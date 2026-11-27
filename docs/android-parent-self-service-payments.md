# Android parent self-service payment (QA demo)

## Scope

The parent workspace exposes the existing I-LEARN portal payment contract for linked-child assessments in the **QA** Android flavor only. The Live flavor remains read-only until a real payment provider and verified provider callback/webhook are integrated.

## Existing API contract used

- `POST /v1/portal/me/payments` with `{ assessmentId, amount, method }`, where method is `GCASH` or `MAYA`.
- `POST /v1/portal/me/payments/:id/confirm`.

The backend resolves the caller from the JWT. A parent can pay only an assessment belonging to a linked child; the client never supplies a student ID. The server enforces the current outstanding balance, tenant scope, transaction locks, audit trail and pending-to-confirmed transition.

## Safety behavior

- QA UI labels the flow as a simulation and states that no money moves.
- Live UI does not show payment initiation or confirmation actions.
- The parent API client disables transparent connection retries for these non-idempotent POST requests.
- The view model serializes actions, validates the displayed balance, and asks the user to refresh payment history after an ambiguous network failure rather than silently retrying.
- Offline/cached family records are read-only.
- The server remains authoritative; client validation is only an early usability guard.

## Verification

- `ParentWorkspaceViewModelTest` covers invalid assessment, invalid/over-balance amount, decimal precision and method allow-list.
- Android CI runs QA and Live unit-test tasks and assembles both APK flavors.
- Backend disposable CI finance integration verifies parent and student initiation/confirmation, cross-family denial, over-balance rejection and statement reconciliation.

No production payment was created or confirmed by this implementation.
