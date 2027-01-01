# Changelog

## [Unreleased] - MAHDI-ANDROID

### Fixed
- **`linux/buddy-update`**: Added pre-install free disk space check (512 MB minimum), exponential-backoff retry (3 attempts) for `npm view` and `npm install`, and post-install `command -v "$bin"` verification so missing binaries (e.g. `opencode: not found`) fail loudly with a clear message.
- **`app/src/main/AndroidManifest.xml`**: Changed `MainActivity` `android:launchMode` from `singleTask` to `singleTop` to prevent unexpectedly closing child activities.
- **`CheckActivity.java` & `SetupActivity.java`**: Guarded `Intent.ACTION_VIEW` launches with `resolveActivity(getPackageManager()) != null` and added a user-facing `Toast` (`R.string.signin_no_browser`) when no browser is available.

### Audited (No issue found / Already handled)
- `getWindowsOnAllDisplays()`: Not called anywhere in `app/src/main/`.
- `bgSheetUpdate` / `toChat.run`: Not present in `app/src/main/`.
- `SignInActivity.java`: Already catches exceptions and shows `R.string.signin_no_browser` / `R.string.signin_no_browser_page` Toasts.

### Blocked / Pending Environment
- Building, linting, testing, and signing (`./gradlew lint`, `./gradlew test`, `./gradlew assembleRelease`) require JDK 17+, Gradle, and Android SDK (`platform-tools`, `build-tools 34+`, `platforms android-34`), which are not installed in the current environment.
- Pushing and releasing to `m777m44/MAHDI-ANDROID` require GitHub authentication as `m777m44` (current `gh` session is `zxcvbnm0099` with read-only access).
