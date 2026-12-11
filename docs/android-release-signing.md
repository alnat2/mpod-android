# Android APK signing

## Current local delivery

The owner chose the existing signing key for the current single-phone, non-Play-Store use. Build the explicit `localRelease` variant:

```sh
./gradlew :app:assembleLocalRelease
```

This produces the minified `app/build/outputs/apk/localRelease/app-localRelease.apk` with application ID `com.paab.app`. GitHub Actions uploads this explicitly named APK as `paab-local-legacy-signed-apk` and checks its certificate digest and package. It does not publish the APK to Google Play.

**The application identity changed with the mpod → paab rename.** The app previously installed on the owner's phone uses package `com.prod.mpod` (`1.0.51 (52)`), while the current build uses `com.paab.app` (`2.0.0 (2)`). Android treats these as two different applications:

- installing the new APK does **not** update the old one; it appears as a second app;
- the old app's local data (Room database `mpoddy.db`, DataStore settings) is **not** migrated, so the new package starts empty;
- the signing certificate is unchanged (checked-in debug keystore), but it cannot bridge the package change.

Export or capture anything still needed from the old `com.prod.mpod` installation, then uninstall it deliberately. Do not delete the old app expecting the data to carry over, and do not expect the new `versionCode = 2` to be comparable with the previous `52`: the counter restarts with the new package identity.

The current key is in `app/debug.keystore` and has been available through Git history. It is adequate for the owner's controlled local update process, but it is not a private production key. Anyone with the key could sign an APK with the same app identity; that APK would still need to reach the phone and be installed.

## Private release path

The separate `release` variant remains guarded for a future private signing key. It requires a keystore outside Git and all four environment variables below. Missing values or a missing keystore fail the build; the checked-in debug certificate is rejected even if its keystore was copied to another path.

| Variable | Value |
|---|---|
| `PAAB_RELEASE_STORE_FILE` | Absolute path to the private keystore |
| `PAAB_RELEASE_STORE_PASSWORD` | Keystore password |
| `PAAB_RELEASE_KEY_ALIAS` | Signing key alias |
| `PAAB_RELEASE_KEY_PASSWORD` | Signing key password |

Set these in the local environment or a protected CI secret store. Do not commit the keystore, passwords, or an environment file containing them. Do not pass passwords on a command line or enable Gradle debug logging for a signing build.

The `validateReleaseSigning` Gradle task runs before `release` APK/AAB packaging. It lists missing variables, checks that the keystore file and alias exist, and compares the selected certificate with the current checked-in debug certificate. Debug tests and lint remain available without release secrets.

```sh
./gradlew :app:assembleRelease
```

### Automated GitHub Releases

Pushing a tag matching `v*` (for example, `v2.0.0`) triggers `.github/workflows/release.yml`, which:

1. Decodes `PAAB_RELEASE_KEYSTORE_BASE64` into a temporary runner directory and validates all four release secrets (`PAAB_RELEASE_KEYSTORE_BASE64`, `PAAB_RELEASE_STORE_PASSWORD`, `PAAB_RELEASE_KEY_ALIAS`, `PAAB_RELEASE_KEY_PASSWORD`).
2. Runs unit tests, Android-test compilation, Debug/Release lint, and `./gradlew assembleRelease`.
3. Verifies `com.paab.app` packaging and ensures the APK signature is valid and not the checked-in debug certificate.
4. Publishes a GitHub Release named `Paab <tag>` with `paab-<tag>.apk` attached (marking tags containing `-` as prereleases) and deletes the temporary keystore file afterwards.

Before using a privately signed APK to update an existing installation, verify the certificate transition. A plain APK signed only with a different key is rejected as an update; Android does not erase the installed app's data on that failure. Android 13+ supports signing-key rotation through a lineage, but this project has not configured or tested it. Do not uninstall the existing app as a build workaround.

## If distribution through Google Play is planned

Revisit signing before the first Play release. Choose how the app signing key will be protected and whether Play App Signing or a signing-key rotation is needed for continuity with the existing `com.paab.app` installation. The checked-in local key must not be treated as a private production key. Test the chosen update path and data retention before delivering a replacement APK. The current local signing decision does not settle the Play Store signing plan.
