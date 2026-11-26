# API Endpoint Parity Matrix — Source Inventory Pass 1

**Web source:** `kenroot316-maker/i-learn` branch `main` (read-only inspection, 2026-11-26)  
**Android target:** `kenroot316-maker/sfc-connect-android` branch `feat/live-school-api-premium-brown-ui`  
**Status:** Controller-route inventory extracted for the 24 controllers listed in the route inventory. This is not yet a complete endpoint contract or mobile parity verdict.

## Status discipline

- **Not mapped** — controller route identified; corresponding Android workflow has not yet been inspected in this pass.
- **Not verified** — controller route is known, but DTO/service behavior or QA evidence has not been established.
- Do not label an operation QA-verified or production-verified based on declarations, health endpoints, or a screen alone.

All paths below are relative to the API's configured `/v1` prefix where applicable. Controller paths and HTTP methods are extracted from decorators. Role arrays are named where their definitions were not fully enumerated in this pass; consult the source constant and service before implementation.

## Route inventory

### Authentication — `/auth`
| Method | Path | Access / behavior |
|---|---|---|
| POST | `/auth/login` | Public; normalized email, rate-limited, returns access token and user |
| GET | `/auth/me` | JWT |
| PATCH | `/auth/password` | JWT; self only, current-password verification, audit |

Refresh-token and remote logout routes were not present in the inspected controller.

### Announcements — `/announcements`
| Method | Path | Access / behavior |
|---|---|---|
| GET | `/announcements` | All authenticated roles; audience filtered by caller role and tenant RLS |
| POST | `/announcements` | SUPER_ADMIN, CAMPUS_ADMIN; campus admin restricted to own campus |
| POST | `/announcements/suspension` | SUPER_ADMIN, CAMPUS_ADMIN, REGISTRAR, PRINCIPAL; campus/network targeting rules |
| GET | `/announcements/suspension/active` | All authenticated roles |
| DELETE | `/announcements/:id` | Controller declares all roles; service ownership/scope must be checked |

### Academic setup — `/academic`
| Method | Path | Access |
|---|---|---|
| GET | `/academic/overview` | ACADEMIC_READ |
| GET / POST | `/academic/years` | Read: ACADEMIC_READ; create: ACADEMIC_WRITE |
| POST | `/academic/years/:id/terms` | ACADEMIC_WRITE |
| GET / POST | `/academic/sections` | Read: ACADEMIC_READ; create: ACADEMIC_WRITE |
| PATCH | `/academic/sections/:id` | ACADEMIC_WRITE |
| GET / POST | `/academic/subjects` | Read: ACADEMIC_READ; create: ACADEMIC_WRITE |
| GET | `/academic/faculty` | ACADEMIC_READ |
| GET / POST | `/academic/loads` | Read: ACADEMIC_READ; create: ACADEMIC_WRITE |
| PATCH | `/academic/loads/:id` | ACADEMIC_WRITE |
| POST | `/academic/announcements` | ACADEMIC_WRITE |

### Academic reports — `/academic/reports`
| Method | Path | Access |
|---|---|---|
| GET | `/academic/reports/sf9.csv` | REPORTS_ROLES |
| GET | `/academic/reports/sf9-batch.csv` | REPORTS_ROLES |
| GET | `/academic/reports/sf10.csv` | REPORTS_ROLES |
| GET | `/academic/reports/sf5.csv` | REPORTS_ROLES |
| GET | `/academic/reports/sf6.csv` | REPORTS_ROLES |
| GET | `/academic/reports/sf9/:enrollmentId` | REPORTS_ROLES |
| GET | `/academic/reports/sf9-batch/:sectionId` | REPORTS_ROLES |
| GET | `/academic/reports/sf10/:studentId` | REPORTS_ROLES |
| GET | `/academic/reports/remarks-suggestion` | REMARKS_ROLES (includes FACULTY) |
| GET | `/academic/reports/sf5`, `/academic/reports/sf6` | REPORTS_ROLES |

### Admissions staff — `/admissions`
| Method | Path | Access |
|---|---|---|
| GET | `/admissions/windows` | ADMISSIONS_READ |
| GET | `/admissions/applications` | ADMISSIONS_READ |
| GET | `/admissions/applications/:id` | ADMISSIONS_READ |
| POST | `/admissions/applications/:id/decision` | ADMISSIONS_WRITE |
| POST | `/admissions/applications/:id/reopen` | ADMISSIONS_WRITE |
| POST | `/admissions/campus-code/rotate` | ADMISSIONS_WRITE |
| GET / POST | `/admissions/windows/:windowId/requirements` | Read: ADMISSIONS_READ; create: ADMISSIONS_WRITE |
| PATCH / DELETE | `/admissions/requirements/:id` | ADMISSIONS_WRITE |
| POST | `/admissions/applications/:id/documents/:documentId/status` | ADMISSIONS_WRITE |

### Admissions public applicant flow — `/admissions/public`
| Method | Path | Access / behavior |
|---|---|---|
| GET | `/admissions/public/campuses/:code` | Public campus lookup |
| POST | `/admissions/public/applications` | Public draft creation |
| GET / PATCH | `/admissions/public/applications/:reference` | Draft read/update; draft token |
| POST | `/admissions/public/applications/:reference/documents/:requirementCode` | Applicant document upload |
| POST | `.../documents/:requirementCode/defer` | Applicant deferral |
| POST | `.../documents/:requirementCode/declare` | Applicant declaration |
| POST | `/admissions/public/applications/:reference/submit` | Applicant submission |
| POST | `/admissions/public/lookup` | Public application lookup |
| GET | `/admissions/public/applications/:reference/status` | Tracking code / client-IP controls |
| GET | `/admissions/public/documents/:assetId` | Token-protected document serving |

### Attendance — `/attendance`
| Method | Path | Access |
|---|---|---|
| GET | `/attendance/roster` | ATTENDANCE_READ |
| POST | `/attendance/mark` | ATTENDANCE_WRITE |
| GET | `/attendance/summary` | ATTENDANCE_READ |
| GET | `/attendance/sf2` | ATTENDANCE_READ |
| GET / POST | `/attendance/sessions` | Read: ATTENDANCE_READ; open: ATTENDANCE_WRITE |
| GET | `/attendance/sessions/:id` | ATTENDANCE_READ |
| PATCH | `/attendance/sessions/:id/close` | ATTENDANCE_WRITE |
| POST | `/attendance/scan` | ATTENDANCE_SCAN |
| GET | `/attendance/scans/recent` | ATTENDANCE_READ |
| GET | `/attendance/scan-log` | ATTENDANCE_READ |
| POST | `/attendance/staff/scan` | ATTENDANCE_SCAN |
| GET | `/attendance/staff/me` | Authenticated; own staff month |
| GET | `/attendance/staff` | ATTENDANCE_OVERSIGHT |

### Grading — `/grading`
| Method | Path | Access / important workflow |
|---|---|---|
| GET | `/grading/sheet` | GRADE_READ |
| POST | `/grading/scores` | GRADE_WRITE; service limits faculty to own load |
| POST | `/grading/finalize` | GRADE_WRITE |
| POST | `/grading/lock` | GRADE_WRITE; requires reviewed class record |
| POST | `/grading/unlock` | SUPER_ADMIN, CAMPUS_ADMIN only; break-glass |
| POST | `/grading/review/reviewed` | GRADE_APPROVE |
| GET | `/grading/reviews` | GRADE_APPROVE |
| POST | `/grading/unlock-requests` | GRADE_WRITE |
| GET | `/grading/unlock-requests` | GRADE_READ; faculty sees own requests |
| POST | `/grading/unlock-requests/:id/decide` | GRADE_APPROVE |
| GET | `/grading/subject-groups` | GRADE_META_READ (includes STUDENT, PARENT) |

### Elections — `/elections`
These routes intentionally rely on service-level authorization rather than static `@Roles` decorators. Never infer permission from route visibility alone.
| Method | Path |
|---|---|
| GET | `/elections/mine` |
| GET / POST | `/elections/admin`, `/elections` |
| GET / PATCH | `/elections/:id`, `/elections/:id/admin` |
| POST / PATCH / DELETE | `/elections/:id/positions`, `/elections/:id/positions/:positionId` |
| POST / PATCH / DELETE | `/elections/:id/candidates`, `/elections/:id/candidates/:candidateId` |
| POST / DELETE | `/elections/:id/officers`, `/elections/:id/officers/:officerId` |
| GET | `/elections/:id/roll`, `/elections/:id/audit`, `/elections/:id/ballot`, `/elections/:id/live`, `/elections/:id/results`, `/elections/:id/chain` |
| POST | `/elections/:id/open`, `/elections/:id/close`, `/elections/:id/publish`, `/elections/:id/cancel`, `/elections/:id/vote`, `/elections/:id/verify`, `/elections/:id/reactions` |

### Tasks and student task lifecycle — `/tasks`, `/student/tasks`
No static `@Roles` list is used by design; the service resolves caller scope and ownership.
| Method | Path |
|---|---|
| GET | `/tasks/loads`, `/tasks/learner/:studentId`, `/tasks`, `/tasks/:id`, `/tasks/:id/board`, `/tasks/:id/board.csv`, `/tasks/:id/grading`, `/tasks/:id/push-preview`, `/tasks/:id/analytics` |
| POST / PATCH / DELETE | `/tasks`, `/tasks/:id` |
| POST | `/tasks/:id/publish`, `/tasks/:id/archive`, `/tasks/:id/unarchive`, `/tasks/:id/duplicate`, `/tasks/:id/submissions/:submissionId/grade`, `/tasks/:id/students/:studentId/override`, `/tasks/:id/bulk`, `/tasks/:id/push-to-gradebook`, `/tasks/:id/questions`, `/tasks/:id/questions/:questionId/options` |
| PATCH / DELETE | `/tasks/:id/questions/:questionId`, `/tasks/:id/questions/:questionId/options/:optionId`, `/tasks/:id/students/:studentId/override` |
| GET | `/student/tasks`, `/student/tasks/:id`, `/student/tasks/:id/submission` |
| POST | `/student/tasks/:id/start`, `/student/tasks/:id/submit` |
| PATCH | `/student/tasks/:id/autosave` |

### Finance — `/finance`
Finance office roles are ACCOUNTING, SUPER_ADMIN, CAMPUS_ADMIN. Student/parent statement route is separate.
| Method | Path |
|---|---|
| GET | `/finance/overview`, `/finance/fee-items`, `/finance/assessments`, `/finance/assessments/bulk-preview`, `/finance/academic-years`, `/finance/sections`, `/finance/payments`, `/finance/students/:studentId/statement`, `/finance/reports/collections`, `/finance/reports/aging`, `/finance/reports/aging.csv` |
| POST | `/finance/fee-items`, `/finance/assessments`, `/finance/assessments/bulk`, `/finance/payments`, `/finance/payments/:id/confirm`, `/finance/payments/:id/refund`, `/finance/payments/:id/void` |
| PATCH | `/finance/fee-items/:id` |

### Other controller routes
| Controller | Method / path | Access notes |
|---|---|---|
| Excuses | POST `/excuses`; GET `/excuses`, `/excuses/summary`, `/excuses/mine`; POST `/excuses/:id/decide` | Parent submits; reviewer roles decide; parent views own scope |
| Faith | GET `/faith/overview`, `/sacraments`, `/events`, `/events/:id/attendance`, `/service-logs`, `/reports`; POST/PATCH/DELETE for sacraments and events; PUT event attendance; POST service logs/review | FFC, SUPER_ADMIN, CAMPUS_ADMIN; feature gate must also be enforced |
| Notifications | GET `/notifications`, `/unread-count`; POST `/read-all`, `/:id/read`; POST `/announce` | Personal read/mark routes use authenticated identity; announce: REGISTRAR, CAMPUS_ADMIN, SUPER_ADMIN |
| Student portal | GET `/portal/me`, `/me/schedule`, `/me/grades`, `/me/attendance`, `/me/finance`, `/me/faith`; POST `/me/payments`, `/me/payments/:id/confirm`; GET `/children`, `/children/:id` | Student self; parent children; payment self-service STUDENT/PARENT |
| Enrollment | GET `/enrollment`, `/students`, `/students/:id`, `/candidates`, `/sf1`, `/sf1.csv`; POST `/enrollment`, `/batch`; PATCH `/:id` | ENROLLMENT_READ / ENROLLMENT_WRITE |
| Audit | GET `/audit`, `/audit/export` | SUPER_ADMIN, CAMPUS_ADMIN, HR_OFFICER, PRINCIPAL |
| Health | GET `/health`, `/health/ready`, `/health/live` | Health/readiness only; not feature verification |
| Media | POST `/media`; GET `/media/:id/url`, `/:id`; DELETE `/media/:id` | Guards vary by route; ADMIN_ROLES / STAFF_ROLES and tenant ownership require service review |
| Network | GET `/network/summary` | SUPER_ADMIN, HR_OFFICER |
| Profiles | GET/PATCH `/profiles/me`; GET `/profiles/:personId`; PATCH `/profiles/:personId` | Self profile; official edit roles SUPER_ADMIN, CAMPUS_ADMIN, REGISTRAR; readers/service scope require source review |
| Students | GET/POST `/students` | GET and create have separate role gates; create: SUPER_ADMIN, CAMPUS_ADMIN, REGISTRAR |
| Tenancy | GET/POST `/tenancy/organizations`; GET/POST `/tenancy/campuses`; GET/PATCH `/tenancy/campuses/:id` | Organization create/list and campus create/update are SUPER_ADMIN; campus detail has additional HR_OFFICER/CAMPUS_ADMIN read access |
| Users | GET/POST `/users`; PATCH `/users/:id`, `/users/:id/password` | Read: SUPER_ADMIN, HR_OFFICER, CAMPUS_ADMIN; create/update: SUPER_ADMIN, CAMPUS_ADMIN; password route has broader HR_OFFICER gate |

## Key security implications for Android

1. Pass the authenticated campus context only as issued/resolved by the server session. Do not let a user select arbitrary `x-tenant-id` values.
2. Do not copy route role arrays into client-side security decisions. The API is authoritative; client-side gating is only navigation/presentation.
3. Elections and Tasks intentionally use service-level scope resolution. A generic role whitelist would be incorrect.
4. Grading, attendance, finance, admissions, enrollment, and student/parent self-service are separate permission domains, even when they share screens or data.
5. Sensitive write actions (vote, grades, payment confirmation/refund/void, admissions decisions, enrollment changes, user administration) require explicit UX confirmation, server authorization, QA-only mutation tests, and audit evidence.
6. Feature-gated modules (especially Faith and Tasks) must be hidden/blocked when the campus flag is off; hiding a menu is not sufficient authorization.

## Remaining work before parity status can be assigned

- Extract DTO schemas, validation constraints, service ownership rules, state transitions and tenant/RLS behavior for every route group.
- Inspect every Android Retrofit API, repository, ViewModel, Compose screen and navigation destination on the target branch.
- Build per-role × feature × action × scope mapping for all 11 canonical roles.
- Verify complete workflows in isolated QA, including unauthorized-role rejection, JHS/SHS/College differences, session expiry and error states.
- Attach test and source evidence to each row. No production write testing.

**Important:** This file records a controller inventory pass, not proof that every listed web feature exists in Android or that any Android workflow is currently verified.
