# I-LEARN Web Route and API Controller Inventory

**Source:** `kenroot316-maker/i-learn`, branch `main`
**Tree SHA inspected:** `4536a086de0141fb8c1ff61f666f48721a3f78b9`
**Status:** Initial filesystem inventory generated; route behavior and API mapping still require per-file review.

## Summary

- Web App Router page files (`page.tsx`): **71**.
- API controller files: **24**.
- The inventory includes dynamic routes (for example `[id]`) as distinct page templates.
- A page file is not necessarily a unique user-visible feature: shared components, conditional rendering, query states and actions must be inspected separately.
- Controller files may expose multiple HTTP methods and nested endpoints; endpoint counts are not inferred from file counts.

## Web page inventory by route group

### account (1 page files)

- `/(account)/account/page.tsx`

### admin (11 page files)

- `/(admin)/admin/announcements/page.tsx`
- `/(admin)/admin/attendance/page.tsx`
- `/(admin)/admin/audit/page.tsx`
- `/(admin)/admin/campuses/[id]/page.tsx`
- `/(admin)/admin/campuses/page.tsx`
- `/(admin)/admin/elections/[id]/page.tsx`
- `/(admin)/admin/elections/page.tsx`
- `/(admin)/admin/network/page.tsx`
- `/(admin)/admin/page.tsx`
- `/(admin)/admin/staff/page.tsx`
- `/(admin)/admin/users/page.tsx`

### apply (4 page files)

- `/(apply)/apply/new/page.tsx`
- `/(apply)/apply/page.tsx`
- `/(apply)/apply/status/page.tsx`
- `/(apply)/apply/submitted/page.tsx`

### faculty (10 page files)

- `/(faculty)/faculty/announcements/page.tsx`
- `/(faculty)/faculty/attendance/page.tsx`
- `/(faculty)/faculty/classes/page.tsx`
- `/(faculty)/faculty/gradebook/page.tsx`
- `/(faculty)/faculty/page.tsx`
- `/(faculty)/faculty/students/page.tsx`
- `/(faculty)/faculty/tasks/[id]/grading/page.tsx`
- `/(faculty)/faculty/tasks/[id]/page.tsx`
- `/(faculty)/faculty/tasks/[id]/questions/page.tsx`
- `/(faculty)/faculty/tasks/page.tsx`

### faith (5 page files)

- `/(faith)/faith/page.tsx`
- `/(faith)/faith/reports/page.tsx`
- `/(faith)/faith/retreats/page.tsx`
- `/(faith)/faith/sacraments/page.tsx`
- `/(faith)/faith/service/page.tsx`

### finance (5 page files)

- `/(finance)/finance/assessments/page.tsx`
- `/(finance)/finance/fees/page.tsx`
- `/(finance)/finance/page.tsx`
- `/(finance)/finance/payments/page.tsx`
- `/(finance)/finance/reports/page.tsx`

### parent (5 page files)

- `/(parent)/parent/announcements/page.tsx`
- `/(parent)/parent/children/[id]/page.tsx`
- `/(parent)/parent/children/page.tsx`
- `/(parent)/parent/page.tsx`
- `/(parent)/parent/payments/page.tsx`

### registrar (10 page files)

- `/(registrar)/registrar/academic/page.tsx`
- `/(registrar)/registrar/admissions/[id]/page.tsx`
- `/(registrar)/registrar/admissions/page.tsx`
- `/(registrar)/registrar/announcements/page.tsx`
- `/(registrar)/registrar/approvals/page.tsx`
- `/(registrar)/registrar/enrollment/page.tsx`
- `/(registrar)/registrar/page.tsx`
- `/(registrar)/registrar/reports/page.tsx`
- `/(registrar)/registrar/students/[id]/page.tsx`
- `/(registrar)/registrar/students/page.tsx`

### root (4 page files)

- `/dashboard/page.tsx`
- `/notifications/page.tsx`
- `/page.tsx`
- `/sign-in/page.tsx`

### scan (1 page files)

- `/(scan)/scan/page.tsx`

### student (9 page files)

- `/(student)/student/announcements/page.tsx`
- `/(student)/student/attendance/page.tsx`
- `/(student)/student/faith/page.tsx`
- `/(student)/student/fees/page.tsx`
- `/(student)/student/grades/page.tsx`
- `/(student)/student/page.tsx`
- `/(student)/student/schedule/page.tsx`
- `/(student)/student/tasks/[id]/page.tsx`
- `/(student)/student/tasks/page.tsx`

### vote (6 page files)

- `/(vote)/vote/[id]/ballot/page.tsx`
- `/(vote)/vote/[id]/page.tsx`
- `/(vote)/vote/[id]/receipt/page.tsx`
- `/(vote)/vote/[id]/results/page.tsx`
- `/(vote)/vote/[id]/verify/page.tsx`
- `/(vote)/vote/page.tsx`

## API controller inventory

- `apps/api/src/modules/academic/academic.controller.ts`
- `apps/api/src/modules/academic/reports.controller.ts`
- `apps/api/src/modules/admissions/admissions.controller.ts`
- `apps/api/src/modules/admissions/admissions.public.controller.ts`
- `apps/api/src/modules/announcements/announcements.controller.ts`
- `apps/api/src/modules/attendance/attendance.controller.ts`
- `apps/api/src/modules/audit/audit.controller.ts`
- `apps/api/src/modules/auth/auth.controller.ts`
- `apps/api/src/modules/elections/elections.controller.ts`
- `apps/api/src/modules/enrollment/enrollment.controller.ts`
- `apps/api/src/modules/excuses/excuses.controller.ts`
- `apps/api/src/modules/faith/faith.controller.ts`
- `apps/api/src/modules/finance/finance.controller.ts`
- `apps/api/src/modules/grading/grading.controller.ts`
- `apps/api/src/modules/health/health.controller.ts`
- `apps/api/src/modules/media/media.controller.ts`
- `apps/api/src/modules/network/network.controller.ts`
- `apps/api/src/modules/notifications/notifications.controller.ts`
- `apps/api/src/modules/portal/portal.controller.ts`
- `apps/api/src/modules/profiles/profiles.controller.ts`
- `apps/api/src/modules/students/students.controller.ts`
- `apps/api/src/modules/tasks/tasks.controller.ts`
- `apps/api/src/modules/tenancy/tenancy.controller.ts`
- `apps/api/src/modules/users/users.controller.ts`

## API security and data-scope files identified
- `apps/api/src/modules/auth/jwt-auth.guard.ts` — JWT authentication guard.
- `apps/api/src/modules/auth/roles.decorator.ts` and `roles.guard.ts` — route-level role metadata and enforcement.
- `apps/api/src/common/tenant-context.ts` and `with-tenant.ts` — tenant context and scoped database operations.
- `apps/api/prisma/schema.prisma` — authoritative data model and enum definitions.
- `docs/PERMISSION-MATRIX.md` — documents route-level role gates and service-level narrowing; explicitly says controller code wins if the matrix is stale.
- `apps/api/src/modules/audit/audit.controller.ts` and `audit.service.ts` — audit trail surfaces and write recording.

## First confirmed role-gating observations
- Admin web layout allows `SUPER_ADMIN`, `CAMPUS_ADMIN`, `HR_OFFICER`.
- Faculty web layout uses `FACULTY_ROLES`; the exact array must be read from its source file before treating it as an authoritative route gate.
- Faith portal layout allows `FFC`, `SUPER_ADMIN`.
- Finance portal layout allows `ACCOUNTING`, `SUPER_ADMIN`.
- Parent portal layout allows `PARENT`.
- Registrar portal layout allows `REGISTRAR`, `PRINCIPAL`, `DEAN` via `REGISTRAR_ROLES`.
- Student portal layout allows `STUDENT`.
- Public applicant, scan, voting, account, notifications and dashboard routes have separate route-level or session behavior; inspect their own source before assigning role coverage.

## Critical permission findings from `docs/PERMISSION-MATRIX.md`
- Route roles are only the coarse gate. Services further narrow access by own load, own campus, own data, relationships, state machine and feature flags.
- Campus RLS uses `x-tenant-id` to establish tenant context; mobile requests must not invent or reuse another user's campus identifier.
- Academic setup writes are restricted to `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`; leadership and faculty read access differs from write access.
- Faculty gradebook writes are constrained to the teacher's own loads and locked-term state; principal/registrar review and approval gates apply.
- Attendance teacher operations are constrained to own sections; attendance scanning has a broader operator rule, while students and parents are excluded from scan operations.
- Finance office operations are restricted to `ACCOUNTING`, `SUPER_ADMIN`, `CAMPUS_ADMIN`; student/parent payment self-service uses separate portal routes.
- Tenant administration writes and campus feature-flag updates are Super Admin only; Campus Admin campus detail is limited to own campus.
- Tasks deliberately use service-level load ownership rather than a static `@Roles` decorator; learner task routes are scoped to the learner's own submissions.
- Faith Formation and Tasks are feature-gated; disabled campus features must remain unavailable even if a user has a role that otherwise qualifies.

## Next required source inspection
1. Read each portal navigation source (`components/portal/shell.tsx`, `components/*/types.ts`, `components/admin/shared.tsx`) and record exact menu entries and visibility rules.
2. Read every page and the components it imports to enumerate actions, dialogs, forms, tabs, filters, file operations and state transitions.
3. Read every controller and corresponding service/DTO to extract each HTTP method, path, request/response shape, role decorator and service-level check.
4. Compare every extracted operation to Android API declarations, repository implementations, ViewModels and Compose screens.
5. Add a row per operation to the parity matrix; mark `contract only`, `UI only`, `partially wired`, `QA verified` or `production verified` only with evidence.

## Safety
- This is a read-only source inventory. No production data or database was modified.
- Do not use production for automated write testing. Use isolated QA fixtures.
- No claim of complete feature parity is made by this inventory.