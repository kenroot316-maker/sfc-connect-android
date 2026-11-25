# SFC Connect — Android

SFC Connect is the native Android companion app for Saint Francis College, Guihulngan City, Negros Oriental.

## Product principles

- One app for students, faculty, parents/guardians, administrators, and superadmins.
- Role-aware navigation and experiences after sign-in.
- Server-enforced authorization remains authoritative for every protected action.
- The existing I-LEARN backend and central database remain authoritative.
- The Android app communicates with the backend through HTTPS APIs only; it never connects directly to PostgreSQL/Neon.
- School visual identity: warm brown, ivory, and antique gold. The official school crest must be used unchanged.

## Current Android foundation

- Kotlin and Jetpack Compose with Material 3.
- MVVM / ViewModel state flows and repository boundaries.
- Navigation Compose with a signed-in bottom-navigation shell (Home, Services, Inbox, Profile).
- Retrofit / OkHttp for HTTPS API access and Gson serialization.
- Android Keystore-backed AES-GCM token storage.
- An account-scoped encrypted local JSON cache using Android Keystore AES-GCM; each cached snapshot has a 24-hour maximum age.
- Read-only offline session fallback for up to 24 hours after the last validated online session.
- Offline actions are disabled: the app does not queue ballots, notifications acknowledgements, admissions decisions, payments, or other school transactions for later replay.

## Offline data currently cached

- Student: profile, schedule, published grades, and attendance.
- Faculty: assigned teaching loads and schedules.
- Parent: linked learner summaries and child details opened while online.
- Academic catalogue: academic years, sections, subjects, faculty directory, and class loads.
- Communication: school announcements, notifications, and unread count.

Offline snapshots are displayed as read-only and marked as cached. Sign-out clears the local session and cache for that account. Data that has not been synced on the device remains unavailable offline. Elections, voting, admissions administration, and other sensitive transactions still require a live authorized API connection.

## QA safety boundary

- Debug builds are pinned to the isolated SFC Connect QA API: `https://i-learn-qa-api.vercel.app/`.
- Release builds intentionally have an empty API base URL and are not connected to production.
- QA-only test records and mock payment behavior must remain isolated from production.
- Do not point development builds at production unless a separate, explicitly approved safety plan is in place.

## Build and CI

- Android CI runs on the Windows self-hosted runner labeled `sfc-android`.
- CI runs unit tests, assembles the debug APK, and uploads the artifact.
- Open the project in a compatible Android Studio release and allow Gradle sync.

## Security

Never place database credentials, API secrets, signing keys, or production tokens in source control. Never store access tokens or cached personal school records in plaintext. Do not treat locally cached identity as authorization for a write operation; the backend must validate every live transaction.
