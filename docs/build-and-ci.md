# Build and CI

## Continuous integration
The GitHub Actions workflow runs on pushes to `main`, pull requests targeting `main`, and manual dispatch. It checks out the repository, selects JDK 17, installs the pinned Gradle 8.13 toolchain, runs the QA/Live unit-test suites, and assembles both debug APK variants.

Pull-request runs deliberately skip APK artifact uploads: they still compile and assemble both variants, but do not consume repository artifact quota for every review update. A push to `main` or a manual workflow dispatch uploads short-lived QA and Live debug APK artifacts. The workflow does not sign or publish a release APK, deploy to Vercel, or access school production systems.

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
