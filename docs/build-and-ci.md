# Build and CI

## Continuous integration
The Android CI workflow runs on GitHub-hosted `ubuntu-latest` runners — no self-hosted runner is required — on pushes to `main`, pull requests targeting `main`, and manual dispatch. It:
1. Checks out the repository.
2. Applies the RAM-aware Gradle performance profile detected at job start (`maximum` on standard runners: 5 GB JVM heap, 4 workers, parallel execution; automatically degrades to `fast` below ~9 GB of available RAM and notes it in the job summary).
3. Sets up JDK 17 (Temurin) via `actions/setup-java`.
4. Pins the Android SDK components the build declares: `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
5. Installs Gradle 8.13 via `gradle/actions/setup-gradle`, which also caches `~/.gradle` between runs.
6. Runs both flavor unit-test suites (`:app:testQaDebugUnitTest`, `:app:testLiveDebugUnitTest`).
7. Assembles QA and live debug APKs and uploads them as separate short-lived artifacts with retry-verified uploads.

The workflow does not sign or publish a release APK, deploy to Vercel, or access school production systems.

## Local build
Install JDK 17 and Android SDK Platform 36, then run:

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```

A Gradle wrapper is not included yet. It should be generated and committed from a trusted local Gradle installation so its wrapper JAR can be verified and pinned. CI currently pins Gradle 8.13 explicitly.

## Release security
- Cleartext HTTP traffic is disabled by the Android network security configuration.
- Release signing credentials must be supplied through protected CI secrets only when release signing is introduced.
- Never commit keystores, passwords, service account JSON, API secrets, or production tokens.
