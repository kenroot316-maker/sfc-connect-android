# SFC Connect — Android

SFC Connect is the native Android companion app for Saint Francis College, Guihulngan City, Negros Oriental.

## Product principles
- One app for students, faculty, parents/guardians, administrators, and superadmins.
- Role-aware experiences backed by server-enforced authorization.
- The existing I-LEARN backend and central database remain authoritative.
- The Android app communicates with the backend through HTTPS APIs only; it never connects directly to PostgreSQL/Neon.
- School visual identity: warm brown, ivory, and antique gold. The official school crest must be used unchanged.

## Project status
This repository contains the initial Android foundation. API contracts, authentication integration, push registration, and feature modules will be added only after their backend behavior has been verified.

## Technology
- Kotlin and Jetpack Compose
- MVVM with repository boundaries
- Retrofit / OkHttp for HTTPS API access
- Kotlin serialization
- Hilt for dependency injection
- Room only for explicitly approved local caching
- Android Keystore-backed token protection
- WorkManager and Firebase Cloud Messaging when the backend integration is ready

## Build
Open this project in a compatible Android Studio release and allow Gradle sync. The project targets Android API 36 and supports Android 8.0 (API 26) and newer.

## Safety
Never place database credentials, API secrets, signing keys, or production tokens in source control. Do not point development builds at production until an explicitly approved test plan and environment configuration exist.
