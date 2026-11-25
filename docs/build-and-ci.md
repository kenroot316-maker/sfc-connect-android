# Build and CI

## Continuous integration
The GitHub Actions workflow runs on pushes to `main`, pull requests targeting `main`, and manual dispatch. It:
1. Checks out the repository.
2. Sets up JDK 17.
3. Installs Gradle 8.13 through the Gradle setup action.
4. Runs local unit tests.
5. Assembles a debug APK.
6. Publishes the debug APK as a short-lived workflow artifact.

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
