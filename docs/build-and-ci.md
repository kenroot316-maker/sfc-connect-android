# Build and CI

## Supported build environment

- Windows 11 or a current 64-bit desktop OS.
- JDK 17 (CI pins a verified JDK 17+ installation).
- Gradle 8.13.
- Android SDK Platform 36 and Build Tools 36.0.0.
- SSD storage is strongly preferred for the Android SDK, Gradle caches and project workspace.

The repository currently has one Android Gradle module (`:app`). The build uses the QA and Live product flavors. Gradle can parallelize eligible tasks and compiler work, but adding more worker threads does not create independent module-level work until the app is split into multiple Gradle modules.

## Adaptive local laptop build (Windows PowerShell)

Install JDK 17, Android SDK Platform 36 / Build Tools 36.0.0, and Gradle 8.13, then open PowerShell in the repository root.

Build and test both APK variants in one Gradle invocation:

```powershell
powershell -ExecutionPolicy Bypass -File .github/scripts/build-android.ps1 -Variant both -Profile maximum
```

Build only the isolated QA APK:

```powershell
powershell -ExecutionPolicy Bypass -File .github/scripts/build-android.ps1 -Variant qa -Profile maximum
```

Build only the Live APK:

```powershell
powershell -ExecutionPolicy Bypass -File .github/scripts/build-android.ps1 -Variant live -Profile maximum
```

Use the lower-memory profile while running Android Studio, an emulator, browser-heavy development, or other large applications:

```powershell
powershell -ExecutionPolicy Bypass -File .github/scripts/build-android.ps1 -Variant both -Profile fast
```

The script temporarily writes an adaptive Gradle profile and restores the tracked `gradle.properties` file afterward. It intentionally leaves the local Gradle daemon running to accelerate later builds.

## Laptop performance profiles

The `maximum` profile detects physical RAM and logical CPU threads:

| Machine RAM | Gradle heap baseline | Kotlin daemon heap | Worker cap |
|---|---:|---:|---:|
| 8 GB or less | 2 GB | 1 GB | 2 |
| 16 GB | 4 GB | 2 GB | 4 |
| 32 GB | 6 GB | 2 GB | 6 |
| Above 32 GB | 8 GB | 3 GB | 8 |

The actual worker count is capped by the machine's logical CPU threads. When free memory is low, the script reduces heap and workers automatically. On a 16 GB laptop, close memory-heavy applications and leave several GB free before selecting `maximum`. Select `fast` when the emulator or Android Studio needs memory at the same time.

Practical setup:
- Keep the laptop plugged into its charger and choose Windows **Best performance** power mode while building.
- Keep the project, Android SDK and Gradle user cache on an SSD with healthy free space.
- Avoid deleting Gradle caches between builds; cached dependencies and task outputs are important speedups.
- Use a physical vivo device over USB for installation testing when possible. Run one install/test session at a time rather than running an emulator alongside a memory-heavy build on a 16 GB machine.

Do not start several independent Gradle processes against the same checkout at once. They compete for RAM and CPU and can contend for the same `app/build` outputs. Prefer the single combined Gradle invocation above. Parallelize independent feature development in separate branches/PRs, then integrate and run one authoritative full build.

## Continuous integration

The GitHub Actions workflow runs on pushes to `main`, pull requests targeting `main`, and manual dispatch. It runs on the persistent Windows self-hosted runner labelled `sfc-android`. The workflow:
1. Checks out source.
2. Detects available RAM and CPU threads and configures Gradle.
3. Prepares JDK 17 and Android SDK Platform / Build Tools 36.
4. Runs QA + Live unit tests and assembles both APKs in a single Gradle invocation.
5. Verifies APK signatures, zip alignment, application IDs and minimum SDK metadata.
6. Uploads short-lived QA and Live APK artifacts.

The runner caches the Gradle 8.13 installation and Android SDK outside the per-job workspace. The Gradle dependency/task cache should also be preserved under the runner service account's Gradle user home.

To scale builds across more than one physical machine, register a separate self-hosted runner on each machine with the `sfc-android` label and its own work directory. A future CI matrix can split QA and Live builds across those machines. Do not register multiple runner services against the same workspace, and do not run concurrent Gradle builds on a single 16 GB laptop.

The workflow does not sign or publish a production release APK, deploy to Vercel, or change school records.

## APK verification and device installation

CI uses Android `apksigner`, `zipalign`, and `aapt` to check the generated APKs. For a definitive physical-device install test, connect the vivo Y02t with USB debugging enabled and run on the connected Windows PC:

```powershell
adb devices
adb install -r -t app/build/outputs/apk/qa/debug/app-qa-debug.apk
```

The `adb` output exposes a specific `INSTALL_FAILED_...` reason when Android rejects an APK, which is more diagnostic than the generic installer toast. Do not uninstall a previous app until upgrade/signature compatibility has been checked.

## Release security

- Cleartext HTTP traffic is disabled by the Android network security configuration.
- Release signing credentials must be supplied through protected CI secrets only when release signing is introduced.
- Never commit keystores, passwords, service account JSON, API secrets, or production tokens.
- QA and Live debug APKs are not production-signed release packages.
