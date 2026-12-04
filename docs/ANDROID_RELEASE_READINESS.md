# SFC Connect Android release readiness

## Current build separation

- `qaDebug` is the QA-flavored debug APK.
- `liveDebug` is a development/debug build and is **not** a store release.
- `liveRelease` is the minified Live release variant. Android CI compiles its APK and AAB and checks archive structure; this does not prove production signing or runtime acceptance.
- The manual `Android Production Release (manual)` workflow builds, verifies, and retains a signed Live APK and Android App Bundle. It does not publish to Google Play or deploy the school backend.

## One-time upload-key setup

Use the existing Google Play upload key when the app/package has already been registered in Play Console. Do not generate a replacement key for an existing listing without following Google's key-reset/rotation process.

If no upload key exists yet, generate one on a trusted machine. Keep the file and both passwords private, and retain a separate secure backup:

```powershell
$keyPath = Join-Path $env:USERPROFILE "sfc-connect-upload.jks"
keytool -genkeypair -v -keystore $keyPath -storetype JKS -alias sfc-connect-upload -keyalg RSA -keysize 4096 -validity 10000
```

Convert the keystore into a Base64 string for the GitHub Actions secret. This prints the Base64 value to the clipboard; it does not print the key contents to the terminal:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes($keyPath)) | Set-Clipboard
```

In the private Android repository, open **Settings → Secrets and variables → Actions → New repository secret** and create these four secrets:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 clipboard value from the JKS file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | The alias used above (or the existing Play upload key alias) |
| `ANDROID_KEY_PASSWORD` | Password for that key |

Never commit the JKS file, paste the Base64 value into a chat, add the passwords to Gradle files, or print them in workflow logs. The workflow writes a temporary key copy into the runner temp directory and deletes it at the end of the job. Keep the original upload key and its passwords in a secure, backed-up password manager / vault.

## Running a signed release build

After the four secrets exist:

1. Open **Actions → Android Production Release (manual) → Run workflow**.
2. Enter a version code greater than the version code of the previous Play upload, and the intended version name.
3. Run it on the configured Windows `sfc-android` self-hosted runner.
4. Confirm that the APK passes `apksigner verify` and the AAB passes `jarsigner -verify`.
5. Inspect the SHA-256 manifest and retain the release archive outside the runner's temporary workspace.

The signed outputs are copied to:

`C:\actions-runner\_work\sfc-connect-release-archive\run-<run-id>-attempt-<attempt>\`

The workflow also attempts a one-day GitHub Actions artifact upload. A GitHub artifact-storage quota can block that upload even when the signed local archive succeeded.

## Release acceptance still required

A signed package is not, by itself, production-ready. Before distribution, complete and record:

- Verify the Live API base URL, TLS, production CORS, authentication/session behavior, and supported backend version.
- Test minified release behavior on supported physical Android versions and form factors, including login, offline recovery, uploads, notifications, deep links, and logout.
- Verify all 11 role entry points and every implemented feature against backend permission enforcement. The current automated emulator suite is a role-dashboard/accessibility smoke matrix, not exhaustive end-to-end coverage of all screens and workflows.
- Complete accessibility checks (TalkBack, focus order, touch target sizes, contrast, font scaling) and security review (exported components, backup policy, network configuration, token handling, logging, dependency vulnerabilities).
- Confirm privacy policy, app listing, Data safety disclosures, signing ownership, Play App Signing configuration, and release-track approval in Play Console.
- Run final regression tests against a dedicated staging API/database with synthetic accounts before any production release.

Do not upload or distribute a package until these gates and the school's release approval are complete.


## Downloading debug builds when Actions artifact quota is exhausted

The Android CI now includes an automatic fallback: when either Actions artifact upload is rejected but the validated local APK archive exists, a separate, narrowly permissioned job uploads the QA APK, Live APK, and SHA-256 manifest to a private-repository **draft GitHub Release**. The fallback verifies that all three assets are present and uploaded before allowing the overall workflow to finish successfully. GitHub Release assets use storage separate from the Actions artifact pool; each asset must be under 2 GiB. This is a download fallback, not a production release.

After the workflow completes, open the job summary or the repository's **Releases → Drafts** list to retrieve the APKs and their manifest. The release remains unpublished. The fallback is not verified until a run has actually uploaded all three assets.
