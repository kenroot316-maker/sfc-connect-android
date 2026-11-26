# Finance, Faith, HR, Communication and Portal Crosswalk — Pass 7

**Inspection date:** 2026-11-26
**Update:** Finance mobile integration now exists on `feat/android-finance-readonly-workspace`; this document supersedes its earlier statement that no Finance API or workspace exists.  
**Web source:** kenroot316-maker/i-learn main controllers and permission matrix  
**Android source:** feat/live-school-api-premium-brown-ui API, repository, ViewModel and navigation files  
**Scope:** Static source inspection only. No QA transactions, production operations, APK installation or data mutation was performed.

## 1. Finance and payment services

### Web I-LEARN capability and authorization

The finance office is a separate role workspace. FINANCE_ROLES is ACCOUNTING, SUPER_ADMIN and CAMPUS_ADMIN. The controller exposes finance overview; fee-item list/create/update; assessment list/create; bulk preview and creation; academic-year/section selectors; payment list and record/confirm/refund/void operations; student statements; and collections/aging reports including CSV export.

The portal controller separately exposes student/parent self-service payment creation and confirmation. Student finance reads are self-scoped; the finance office has campus-scoped cashier and administrative operations.

### Android implementation

- Android now declares authenticated read-only GET contracts for `/v1/finance/overview`, `/students/:studentId/statement`, `/reports/collections`, and `/reports/aging`.
- `FinanceRepositoryImpl` maps the web response models, obtains the encrypted session token, passes campus context, and locally limits finance reports to ACCOUNTING, SUPER_ADMIN and CAMPUS_ADMIN. Student statements are allowed for STUDENT/PARENT, with the server's own-student/linked-guardian authorization remaining authoritative.
- A Finance Office Compose screen is wired into role navigation for ACCOUNTING, SUPER_ADMIN and CAMPUS_ADMIN. It shows daily/monthly collections, receivables and pending confirmations with loading, retry and empty states.
- Finance UI has Overview, Collections and Receivables tabs. Collections displays confirmed receipt rows and totals and now supports a date filter plus optional official-receipt range filters; invalid date strings are rejected before the request. Receivables displays aging buckets and outstanding assessments. Student and Parent workspaces now request the detailed statement with the backend-returned student ID or a linked-child ID from the guardian's own children list. They display assessment line items, assessed/paid/outstanding totals, OR/payment history, allocations and unallocated amounts. Parent statement failures fall back to the existing parent-authorized finance summary; student statement failures retain the existing self-scoped finance data.
- Payment recording, confirmation, refund, void, fee-item changes and assessment creation remain intentionally unavailable in the first mobile slice.

**Parity:** Finance office overview, collections and aging plus student/parent detailed statement screens are wired to authenticated API contracts. CI #547 passed for the earlier finance-office commit (`e1d88bf`); the newer student/parent statement UI and wiring require a fresh CI run. Physical-device installation, live account authorization checks, and dedicated access-flow tests remain outstanding. No payment mutation or live test transaction has been performed.

## 2. Faith Formation

### Web I-LEARN capability and authorization

Faith Formation uses FAITH_ROLES = FFC, SUPER_ADMIN, CAMPUS_ADMIN and is additionally protected by the campus Faith Formation feature flag. Routes cover overview; sacrament records (list/create/update/delete); events (list/create/update); event attendance read and recording; service logs (list/create/review); and reports.

The feature flag gates all routes, including reads. A role alone does not enable the service on a campus where the module is off.

### Android implementation

- No Faith API, repository, ViewModel, feature route or Faith Compose screen is present in the inspected branch.
- The student portal does not declare the web student faith route.
- The FFC role currently has no dedicated native feature workspace demonstrated.

**Parity:** Absent. Build a separate FFC workspace with campus-feature awareness, record privacy, role-specific event/service workflows and audit visibility. Do not expose sacrament or formation data through general student/parent screens without verifying web scope and consent.

## 3. Network, HR, campus administration, users and audit

### Web I-LEARN capability and authorization

The current permission matrix and controllers establish distinct management surfaces:
- Network dashboard: GET /v1/network/summary, restricted to SUPER_ADMIN and HR_OFFICER.
- User directory: GET /v1/users, SUPER_ADMIN, HR_OFFICER and CAMPUS_ADMIN; Campus Admin is restricted to own campus.
- User creation: POST /v1/users, SUPER_ADMIN and CAMPUS_ADMIN; Campus Admin cannot assign network roles.
- User update: PATCH /v1/users/:id, SUPER_ADMIN and CAMPUS_ADMIN; campus-admin changes are own-campus only and cannot promote to network roles or move accounts off-campus.
- Password reset: PATCH /v1/users/:id/password, SUPER_ADMIN, HR_OFFICER and CAMPUS_ADMIN, with special protection that only Super Admin may reset a network-level account.
- Tenancy: organization create/list, campus creation and campus feature-flag updates are Super Admin only. Campus detail supports Super Admin, HR Officer and own-campus Campus Admin. Campus list is authenticated for campus pickers.
- Audit feed/export: Super Admin, Campus Admin, HR Officer and Principal, with network/own-campus scoping.
- Staff attendance includes own staff record and role-gated campus-wide oversight.

### Android implementation

- No dedicated API/repository/ViewModel/navigation family was found for Network, HR, Users, Tenancy, Campus administration, Feature flags or Audit.
- The current generic Administration destination and Election Commission route are not a substitute for network/campus controls, user management, staff management or governance audit.
- The Profile screen only displays the authenticated identity and role and supports local sign-out; it does not expose the web's self profile PATCH /v1/profiles/me or staff/account administration.
- There is no Android implementation for user creation, role assignment, account activation/deactivation, administrative password reset, audit search/CSV export or organization/campus settings.

**Parity:** HR/network/campus governance is absent in the inspected Android tree. Implement as distinct workspaces, each using server-issued identity, explicit role grants, campus scoping and confirmation for high-impact changes. Password reset and network-role operations need elevated safeguards and audit proof.

## 4. Communications and announcements

### Web I-LEARN capability and authorization

- Announcements feed and active class-suspension notice are visible to all roles, with service-side audience filtering.
- Announcement publishing is Super Admin/Campus Admin.
- Class-suspension notices are Super Admin, Campus Admin, Registrar and Principal.
- Notification routes include list, unread count, read-all, announce (Registrar/Campus Admin/Super Admin) and mark-one-read.
- This inspected API surface is announcements/notifications; it is not proof of a real-time peer-to-peer chat service.

### Android implementation

CommunicationApi declares:
- GET /v1/notifications
- GET /v1/notifications/unread-count
- POST /v1/notifications/:id/read
- POST /v1/notifications/read-all
- GET /v1/announcements

The repository/ViewModel/screen load the inbox, announcement feed and unread count, support mark-one/all-read, and cache read-only snapshots for up to 24 hours.

Missing:
- Announcement composition/publishing.
- Class-suspension workflows.
- The notification announce route.
- Audience targeting and management tools.
- Push-token registration and verified FCM delivery.
- Real-time one-to-one/group messaging and administrator-configurable who-can-message-whom rules.

**Parity:** Partially wired read/acknowledge inbox only. No private chat, realtime transport, messaging ACL administration or verified push-notification delivery.

## 5. Student, parent and profile portals

### Web I-LEARN capability

Student self-service includes own profile, schedule, grades, attendance, finance and faith routes. Student and Parent can create/confirm their own payments. Parents can read linked children and child details; the backend checks guardian-child relationships. Profiles include own GET/PATCH and role-scoped read/edit of official records.

### Android implementation

| Web surface | Mobile API/UI | Status |
|---|---|---|
| Student own profile | GET /v1/portal/me, student workspace | Read-only |
| Student schedule | GET /v1/portal/me/schedule, student workspace | Read-only |
| Student grades | GET /v1/portal/me/grades, student workspace | Read-only |
| Student attendance | GET /v1/portal/me/attendance, student workspace | Read-only |
| Student finance | GET /v1/portal/me/finance, student workspace | Read-only |
| Student Faith Formation portal | No mobile method | Absent |
| Student/Parent payments | No mobile create/confirm methods | Absent |
| Parent children | GET /v1/portal/children, parent workspace | Read-only |
| Parent child details | GET /v1/portal/children/:id, parent workspace | Read-only |
| Parent child task progress | No mobile method/screen | Absent |
| Own profile edit | No mobile profiles API or edit screen | Absent |
| Official profile record edit | No mobile method/screen | Absent |

The parent portal's child IDs remain server-checked against the guardian relationship. A client-supplied child ID is not authorization. Offline copies are read-only.

## 6. Prioritized implementation sequence

1. Complete Finance Office parity with date/official-receipt filters, exports and QA access tests. Keep payment posting, confirmation, refund and void paths deferred until the transaction state model, receipt contract, audit trail and QA safeguards are verified.
2. Build Faith Formation for FFC and permitted administrators with campus feature-flag enforcement before any data is displayed.
3. Add distinct HR, Network, User Administration, Campus/Tenancy and Audit workspaces; mirror backend role and campus scopes exactly.
4. Expand communications with announcement authoring/targeting, notifications delivery and safe messaging permissions. Treat real-time chat as a separate product feature with a dedicated backend design.
5. Add editable profile and password flows only when the web/API contract and secure credential lifecycle are confirmed.
6. Extend student and parent portals with missing self-service capabilities (payments, faith where enabled, child task progress, files) without widening access beyond the current user's relationships.
7. Use isolated QA for all mutations; production checks remain read-only until separately approved.

**Only the earlier finance-office revision has a passing Android CI build. The latest student/parent statement additions still need CI and physical-device verification. No domain in this pass is production verified.**


## Faith Formation mobile pass

- Added authenticated read-only I-LEARN contracts for `GET /v1/faith/overview`, `/events`, `/sacraments`, and `/service-logs`.
- Added domain mappings and a repository that sends the encrypted session bearer token and active campus context.
- Faith Formation access is locally limited to `FFC`, `SUPER_ADMIN`, and `CAMPUS_ADMIN`; the I-LEARN API remains authoritative and enforces its campus feature gate and RBAC.
- Added a dashboard showing event totals, upcoming events, sacrament totals/by type and read-only sacrament records, pending service-hour logs, approved service hours and read-only service-hour log records, plus event attendance counts.
- Added the service catalog entry only for the authorized roles.
- This slice is read-only. Event creation/editing, attendance marking, sacrament CRUD, service-hour submission/review, and report export remain future work.
- The fresh CI run currently in progress was started before this Faith Formation change; a new run against the latest branch head is required to verify it.


## Governance audit mobile pass

- Added the authenticated read-only `GET /v1/audit` API contract and DTO mapping.
- Added a repository that sends the session bearer token, active campus context, and server-supported filters.
- Added role-gated access for SUPER_ADMIN, CAMPUS_ADMIN, HR_OFFICER, and PRINCIPAL.
- Added a searchable activity feed with actor/action/entity query, entity and action filters, optional campus filter, newest-first display, metadata, and a 200-row interactive limit.
- Campus administrators and principals remain scoped by server-side campus visibility; network roles retain server-side network visibility. The app does not attempt to broaden server permissions.
- Added view-model tests for unavailable repository handling and filter retention.
- CSV export and audit-detail diff presentation remain future work. No audit mutations are exposed.


# Corrective status update — 2026-11-26

This addendum supersedes the stale "Android implementation" and "Parity" statements in sections 2 and 3 above. Those sections describe an earlier inspection snapshot and must not be used as the current status.

## Faith Formation — current Android status

The current branch contains:
- Authenticated read-only calls to `GET /v1/faith/overview`, `/events`, `/sacraments`, and `/service-logs`.
- Domain DTOs and repository mapping for overview, events, sacrament records, and service-hour logs.
- A Faith Formation screen and role navigation.
- Local role visibility limited to `FFC`, `SUPER_ADMIN`, and `CAMPUS_ADMIN`.

The web controller confirms exactly those three roles in `FAITH_ROLES`. Every endpoint also calls the campus Faith feature gate. The Android app does not replace either server-side check. Writes (event CRUD, attendance, sacrament CRUD, service-log submission/review) and report export are not implemented in this mobile slice.

## Governance Audit — current Android status

The current branch contains:
- Authenticated read-only `GET /v1/audit`.
- Supported filters `q`, `entity`, `action`, `campusId`, and `limit`.
- A 200-row default mobile feed, bounded by the backend's 500-row interactive endpoint maximum.
- Role visibility for `SUPER_ADMIN`, `CAMPUS_ADMIN`, `HR_OFFICER`, and `PRINCIPAL`.
- A searchable activity feed with actor/action/entity metadata and newest-first presentation.

The I-LEARN controller confirms the same roles and filter names. The service enforces campus-only rows for Campus Admin/Principal and network visibility for Super Admin/HR Officer. The Android client sends the encrypted session bearer token and campus context; the API remains authoritative. CSV export and audit-detail diff presentation are not yet implemented in Android.

## HR / Network / User / Tenancy parity

No dedicated Android HR, network dashboard, user administration, organization/campus management, or campus feature-flag workspace is claimed as implemented in this pass. These remain future modules and must be built against their actual I-LEARN controllers, DTOs, permission rules, and QA tests.

## Verification

The exact PR head at the time of this inspection was `da4f42ae458b017595dc4ee046a7613090abfcfa`. GitHub reported no pull-request workflow run for that commit. The Android CI workflow is configured to run on pull requests and requires a self-hosted Windows x64 runner with labels `self-hosted`, `Windows`, `X64`, and `sfc-android`. This documentation-only commit is intended to cause a fresh PR validation; a successful build must be confirmed from the resulting run before calling the current source verified.

No production data, account, finance transaction, or database schema was modified by this documentation update.
