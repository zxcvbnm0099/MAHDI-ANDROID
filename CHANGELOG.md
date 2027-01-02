# Changelog

## [4.2.6] - MAHDI-ANDROID (2027-01-02)

### Fixed
- **Codex non-interactive approval failure (`linux/buddy-run`, `HELPER_VERSION` `81 → 82`)**:
  - Passed `-c 'approval_policy="never"'` to `codex exec` and `codex exec resume`, eliminating the `This thread is configured to ask a human for approval. codex exec runs non-interactively and immediately rejects approval requests it receives` error (Mahdi's own MCP approval cards continue handling user approvals).

## [4.2.5] - MAHDI-ANDROID (2027-01-02)

### Removed
- Removed the continuous "هيروس / HEROES" wake-word voice listener (`HeroesWakeService`), its manifest service entry, boot/restart hooks, Settings switch, `Prefs` flags, and `mahdi_heroes_*` localized strings across all 20 locales.

## [4.2.4] - MAHDI-ANDROID (2027-01-01)

### Fixed (Real OpenCode/Claude/Codex Thinking OFF & Silent Background Wake)
- **Root cause found in screen recording**: `linux/buddy-run` (`run_opencode`) was **hardcoding `--thinking`** on OpenCode 2.3+ regardless of the user's `Thinking ON/OFF` toggle, and forwarding every `reasoning` and `<think>…</think>` block to the chat even when `التفكير ✕` was OFF!
- **`linux/buddy-run` (bumped `HELPER_VERSION` `80 → 81` so phones auto-sync on update)**:
  - OpenCode: omits `--thinking` and drops `reasoning` + `<think>…</think>` blocks when `EFFORT` is `off` or `none`.
  - Claude Code: sets `showThinkingSummaries:false` and `--effort low` when `EFFORT` is `off` or `none`.
  - Codex: maps `off`/`none` to `model_reasoning_effort="low"`.
- **`ChatHub.java`**: Passes explicit `"off"` effort when Thinking is OFF, immediately clears active `ses.thought.thinking`, and strengthens `[MODE: FAST]` prompt (understand intent on first try, fewer extra checks/questions, no reasoning chatter).
- **`HeroesWakeService.java`**: Keeps background notification completely silent (`IMPORTANCE_LOW`, no badge/sound/vibration, `VISIBILITY_SECRET`, `setOnlyAlertOnce(true)`), adds `EXTRA_PREFER_OFFLINE` and longer silence window for faster/quieter continuous wake listening.

## [4.2.3] - MAHDI-ANDROID (2027-01-01)

### Fixed & Improved
- **Real Thinking Mode ON/OFF (`ChatHub.java`, `EngineUi.java`, `ChatActivity.java`, `Bubble.java`)**:
  - Fixed `"جارِ التفكير…"` (`hub_thinking`) still appearing when `Thinking` is toggled OFF — now immediately switches to `"جارِ التنفيذ السريع…"` (`mahdi_fast_working`) across all 8 status sites in `ChatHub` and `EngineUi`.
  - When **Thinking OFF**: sends the lowest supported reasoning effort + `[MODE: FAST]` prompt directive so the agent responds immediately, directly, and with fewer unnecessary questions/steps.
  - When **Thinking ON**: sends the highest supported reasoning effort + `[MODE: DEEP THINKING]` prompt directive instructing the agent to act like a careful team leader (plan every step, verify preconditions/screen state, anticipate edge cases, check outcomes before replying).
  - Automatically reminds agents (when Linux tools are active and chat is not incognito) to consult persistent memory (`/root/.buddy/work/buddy-memory/main.md`).
- **4-Corner-Only Ultra-Smooth Bubble Panel Resize (`Bubble.java`)**:
  - Removed flat side-edge bars completely so **only the 4 corners** (top-left, top-right, bottom-left, bottom-right) handle resizing with crisp L-shaped accent brackets.
  - Enabled temporary GPU hardware layer caching (`LAYER_TYPE_HARDWARE`) during drags + `Choreographer` frame sync for silky 60–120 FPS resizing with zero text-reflow stutter.
- **Instant Hands-Free "هيروس / HEROES" Wake Word (`HeroesWakeService.java`)**:
  - Opens the floating bubble **immediately** (zero 450 ms delay, with 250 ms fallback retry if service was connecting).
  - Added `onTaskRemoved()` `AlarmManager` restart so swiping the app from Recents does not stop listening when enabled.
  - Expanded Arabic/English phonetic wake triggers (`هيروش`, `hiros`, `heros`, etc.).

## [4.2.2] - MAHDI-ANDROID (2027-01-01)

### Changed (Full Brand Rename: Buddy → Mahdi)
- Replaced every user-facing `Buddy` name with `Mahdi` across all **60** localization files (`app/src/main/res/values*/strings.xml`, `app/src/full/res/values*/strings_full.xml`, `app/src/screen/res/values*/strings_screen.xml`), including English, Arabic (RTL), French, Spanish, and all other 16 locales.
- Updated `ssh buddy` → `ssh mahdi` (matching `Edition.SSH_HOST = "mahdi"`) and `buddy.apk` → `MAHDI-ANDROID.apk` in user-facing strings.
- Updated `app/src/main/assets/web/index.html` and UI literals in `CheckActivity.java`, `Bubble.java`, `ThoughtRow.java`, and `ChatActivity.java`.
- Preserved internal package/class identifiers, `.buddy/` Linux paths, `buddy-run`, and `MSG_MARK` for 100% compatibility with existing sessions and updates.

## [4.2.1] - MAHDI-ANDROID (2027-01-01)

### Fixed
- **Crash opening Settings (`SecurityException: Must have USE_BIOMETRIC permission`)**:
  - Added `<uses-permission android:name="android.permission.USE_BIOMETRIC" />` to `app/src/main/AndroidManifest.xml`.
  - Wrapped `AppLock.available()` and `AppLock.promptIfNeeded()` in defensive `try/catch (Throwable)` guards so biometric checks never crash on any Android ROM.

## [4.2.0] - MAHDI-ANDROID (2027-01-01)

### Added
- **One-Tap Thinking Mode ON/OFF Toggle (`ChatActivity.java`, `Bubble.java`, `ThoughtRow.java`, `Prefs.java`, `SetupActivity.java`)**:
  - Dedicated `Thinking ON/OFF` toggle pill right beside the model chip in **both** the full chat screen and the floating bubble panel, plus a master switch in **Settings → MAHDI-ANDROID Power Hub**.
  - Turning Thinking OFF hides reasoning rows cleanly and switches reasoning effort to the lowest supported option; turning it ON restores full reasoning effort and display.
- **"هيروس" / "HEROES" Always-Ready Wake Word (`HeroesWakeService.java`, `AccessRestartReceiver.java`, `Edition.java`, `WakeActivity.java`, `app/src/full/AndroidManifest.xml`)**:
  - Foreground microphone listener that stays active even when the phone screen is off or the app is closed (optional switch in Power Hub; off until enabled by user).
  - Recognizes Arabic and English triggers (`هيروس`, `هيروز`, `يا هيروس`, `HEROES`, `Hey Heroes`, etc.).
  - Wakes the screen via `WakeActivity` (respecting Android lock-screen PIN/pattern/biometric security), opens the floating bubble panel, listens for your voice command — or dispatches trailing spoken commands directly to the active agent to control the phone!
- **MAHDI-ANDROID Branding & Rights Notice (`NOTICE`, `SetupActivity.java`, `WakeActivity.java`)**:
  - Added `NOTICE` file declaring `Copyright (c) 2027 MAHDI-ANDROID` (preserving Apache-2.0 upstream attribution), updated Settings footer to `© 2027 MAHDI-ANDROID · v4.2.0 · app.mahdi.android`, and localized `WakeActivity` with `AppLocale.wrap()`.

## [4.1.0] - MAHDI-ANDROID (2027-01-01)

### Added & Improved
- **Smooth 4-Edge & 4-Corner Bubble Panel Resize (`Bubble.java`, `Prefs.java`, `FullSettings.java`)**: Drag any of the 4 edges (Top, Bottom, Left, Right) or 4 corners of the expanded floating bubble panel smoothly at vsync rate (`Choreographer`-throttled, zero stutter!). Subtle rounded accent grip pills show the 4 resize edges, double-tapping any grip resets to default size, custom dimensions persist across sessions, and Settings → Bubble adds a **Reset bubble panel size** button.
- **MAHDI-ANDROID Power Hub in Settings (`SetupActivity.java`)**:
  - **Agent Profiles Manager (`AgentProfiles`)**: View, activate, add (saving current agent/dev-mode + updating home widget), or long-press to delete named profiles.
  - **Persistent Cross-Chat Memory Editor**: Directly view & edit `/root/.buddy/work/buddy-memory/main.md` (with user consent note, never storing passwords/keys) shared across **all 10 agents**!
  - **Biometric App Lock Switch (`AppLock`)**: Toggle fingerprint/device-credential lock right from Settings.
  - **Export Conversation (`ChatExport`)**: One-tap share/export of the active conversation as Markdown.
  - **In-App Update Check**: Direct version check row showing `v4.1.0`.
- **Smart HTTP 429 / 503 Backoff in Connection Tests (`Connections.java`)**: Adds a 1.5 s pause between the reply test and tool-calling test plus automatic 2× backoff retry on `429` / `503` responses (reduces flaky failures on OpenRouter `:free` models and other rate-limited free tiers).
- **Health Dashboard Accuracy (`CheckActivity.java`)**: Changed Linux kernel `4.14.x` from a false-positive red `FAIL` to an amber informational `WARN` (modern Termux `proot 5.1.107.102` starts in ~0.2 s on Xiaomi Redmi Note 8 / kernel `4.14.190`), and enhanced **Repair all** to re-sync live DNS (`Mirrors.apply`) and clear stale temp logs/gates.
- **Rebrand polish**: Updated Settings footer version line from `buddy` to `MAHDI-ANDROID`.

## [4.0.3] - MAHDI-ANDROID (2027-01-01)

### Added (Full In-App Arabic RTL Language Switcher)
- **`AppLocale.java`**: Complete language switcher supporting **Arabic (full RTL)**, English, French, Spanish, and System default across Android 11–16+ (`LocaleManager.setApplicationLocales` on API 33+, `Configuration.setLocale` + `setLayoutDirection` context wrapping on API 30–32, and `DecorView.setLayoutDirection(RTL)`).
- **`BuddyApp.java` & `Screen.java`**: Attached `AppLocale.wrap()` in `attachBaseContext()`, applied RTL window direction in `onCreate()`, and auto-recreated screens in `onResume()` whenever the language changes.
- **`SetupActivity.java` (Settings → Appearance)**: Added a segmented quick switcher (**System / العربية / English**) and a full language picker sheet (**System / العربية / English / Français / Español**).
- **`MainActivity.java`**: Added a compact one-tap **`ع` / `EN`** toggle button right on the top bar for instant switching to Arabic RTL and back.
- **Localization**: Verified all Arabic strings complete (`main`: 2701/2701, `full`: 379/379, `screen`: 86/86) and added new language-switcher strings across all 20 locales.

## [4.0.2] - MAHDI-ANDROID (2027-01-01)

### Added (In-App Live Updater & Permanent Single Signing Key)
- **Permanent single signing keystore**: Configured GitHub Actions to sign every release with the same persistent PKCS12 key (`BUDDY_KEYSTORE_BASE64`, `BUDDY_KEYSTORE_PASSWORD`, `BUDDY_KEY_ALIAS`) and refuse tag releases without it, so every future update installs cleanly directly over the existing version without uninstalling.
- **In-app Update button (`MainActivity.java`)**: Added a dedicated Update button in the top bar that highlights in the accent color whenever a newer release is detected.
- **Live instant release detection (`Updates.java`, `Sideload.java`, `FullSideload.java`)**: Polls GitHub Releases every 60 s while the app is open (`Cache-Control: no-cache`), refreshes the header button state immediately, and automatically opens the update sheet once per new version. Background check interval shortened from 24 h to 15 min.
- **Permanent APK download URL + progress bar (`Updates.java`)**: Downloads from `https://github.com/zxcvbnm0099/MAHDI-ANDROID/releases/latest/download/MAHDI-ANDROID.apk` (with redirect following and no-cache headers) and displays a horizontal progress bar with live percentage (`0%`–`100%`) and bytes downloaded/total.
- **In-app installation (`Updates.java`, `UpdateInstallReceiver.java`, `app/src/full/AndroidManifest.xml`)**: Installs silently via the Background helper when alive, or streams directly into Android's `PackageInstaller.Session` with in-place overlay prompt and clear signature-mismatch guidance (`STATUS_FAILURE_CONFLICT`).
- **Localization**: Added in-app updater strings across all 20 locales (`values-ar`, `values-fr`, `values-es`, etc.).

## [4.0.1] - MAHDI-ANDROID (2027-01-01)

### Fixed (All 10 Agents — DNS & Mirror Resilience)
- **Root cause of `DNS: transient error (try again later)` `[exit 2]`**:
  - **`Mirrors.java`**: Previously, the default server skipped the Android device's live DNS servers and wrote only static `8.8.8.8` / `1.1.1.1`. Now `Mirrors.buildDns()` **always** prepends the phone's live IPv4 DNS servers (checking active network and falling back to all connected networks for VPN/dual-SIM), adds `options timeout:2 attempts:2`, caps at **3 nameservers** (musl libc `MAXNS=3` limit), and uses `# mahdi-dns` so future network changes refresh cleanly.
  - **`Account.java`**: Added `toolsCommand()` around `apk update && apk add` (shared by **all 10 agents**: Claude Code, Codex, OpenCode, Antigravity, Grok, Copilot, Pi, Vibe, Muse, Hermes) with automatic **DNS triad rotation** + **Alpine mirror fallback** (`dl-cdn.alpinelinux.org`, `mirrors.edge.kernel.org`, `mirrors.ustc.edu.cn`, `mirrors.aliyun.com`, `mirror.yandex.ru`). Immediately stops if `Unable to lock database`.
  - **`Account.java`**: Hardened `npm()` (OpenCode, Codex, Pi, Copilot) with `--fetch-retries=4`, DNS triad rotation, and automatic fallback to `https://registry.npmmirror.com/` on repeated failures; hardened `curl` installers (Claude Code, Grok, Muse) with `--retry 4 --retry-delay 2 --retry-all-errors --connect-timeout 20`.
  - **`Linux.java`**: Added multi-mirror fallback with SHA-256 verification to `downloadAlpine()`.
  - **`linux/buddy-agy`, `linux/buddy-vibe`, `linux/buddy-hermes`, `linux/buddy-update`**: Added `curl --retry 4 --retry-all-errors`, `apk` retry loops, and `npmmirror` fallback for npm updates.

## [4.0.0] - MAHDI-ANDROID (2027-01-01)

### Rebrand & Side-by-Side Installation
- Renamed app to **MAHDI-ANDROID** (`app_name`, `share_label`, `service_label`, `rules_service_label`, `shortcut_talk_long`) in EN, AR (RTL), FR, and ES.
- Changed `github` and `fdroid` `applicationId` in `tools/editions.list` to `app.mahdi.android` (keeping `namespace = "app.buddy.assistant"` so Java packages stay intact).
- Changed `HelperKeys` provider authority in `app/src/full/AndroidManifest.xml` from hardcoded `app.buddy.assistant.helper` to `${applicationId}.helper`.
- Assigned dedicated local ports in `app/src/full/java/app/buddy/assistant/Edition.java` (`PORT=8795`, `SSH_PORT=8797`, `ENGINE_PORT=8798`, `SSH_HOST="mahdi"`) so MAHDI-ANDROID can run simultaneously alongside original Buddy (`8765`), Buddy Code (`8775`), and Buddy MCP (`8785`).
- Added `app.mahdi.android` to `OWN_APPS` and updated `CHAT_APP`, `OwnTile`, `shortcuts.xml`, and internal broadcast action constants to `app.mahdi.android.*`.
- Bumped `BuildInfo.VERSION` to `4.0.0` (`VERSION_CODE = 700`).
- Updated `Ui.REPO`, `CheckActivity.ISSUES`, `Updates.API`, and `Installs` release URLs to `m777m44/MAHDI-ANDROID`.

### Fixed
- **`linux/buddy-update`**: Added pre-install free disk space check (512 MB minimum), exponential-backoff retry (3 attempts) for `npm view` and `npm install`, and post-install `command -v "$bin"` verification.
- **`Account.java`**: Hardened `npm()` installer with 512 MB free space check, 3-attempt exponential-backoff retry, and explicit binary existence check before `--version`.
- **`app/src/main/AndroidManifest.xml`**: Changed `MainActivity` `android:launchMode` from `singleTask` to `singleTop`.
- **`AccessRestartReceiver.java`**: Added `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` receiver to restore the accessibility service automatically when phone control is still enabled by the user.
- **Window API & null safety**: Guarded all `getWindowsOnAllDisplays()` calls with `Build.VERSION.SDK_INT >= 30` and null checks (`Background.java`, `HiddenMute.java`, `TakeOver.java`, `ScreenService.java`, `ScreenTools.java`), and null-checked `screen().getWindows()` in `Installs.java`.
- **`ACTION_VIEW` safety**: Guarded `CheckActivity.java`, `SetupActivity.java`, `Ui.openLink()`, and `TermView.java` with `resolveActivity(getPackageManager()) != null` and user-facing `Toast` messages when no browser is installed.
- **`Linux.java`**: Added `kernelVersion()`, `isKernel414()`, and `kernel414Warning()` to detect Linux `4.14.x` kernels (`termux/proot#417`).

### Added
- **Health Dashboard (`SystemStats.java`, `UsageGraphView.java`, `CheckActivity.java`)**: Live CPU/RAM sparkline graphs, kernel 4.14 diagnostic warning, and **Repair all** button.
- **Agent Profiles (`AgentProfiles.java`)**: Named profiles storing agent, model, and developer mode settings.
- **Neon OLED & Material You (`Theme.java`, `Screen.java`)**: Added `Neon OLED` surface preset, Android 12+ dynamic system accent support, and smooth fade activity transitions.
- **Conversation Export/Import (`ChatExport.java`)**: Pure-Java JSON and Markdown serialization/parsing helpers.
- **Smart Notification Grouping (`ReplyNotices.java`)**: Groups notifications per session (`mahdi_session_<id>`).
- **Home Screen Widget (`MahdiWidgetProvider.java`, `mahdi_widget.xml`, `mahdi_widget_info.xml`)**: Status card with quick **New chat** and **Health** buttons.
- **Biometric App Lock (`AppLock.java`)**: Optional `BiometricPrompt` lock (pure Android SDK, disabled by default).
- **Localization**: Added new v4.0.0 strings across all 20 locale files (with Arabic RTL, French, and Spanish translations).

### Verified Locally
- XML well-formedness across all 20 `strings.xml`, layouts, XML resources, and manifests: **PASS**
- `python3 tools/strings_check.py github`: **PASS** (`3119 names used, 3211 defaults`)
- `python3 tools/manifest.py` merged manifest verification: **PASS** (`package="app.mahdi.android"`, `.files` and `.helper` authorities expanded, `MahdiWidgetProvider` & `AccessRestartReceiver` registered)
- `sh -n linux/buddy-update`: **PASS**

### Already Present in Upstream (Verified During Audit)
- Per-session chat draft persistence (`ChatActivity.KEPT`, flushed synchronously in `onPause()`).
- `/root` home folder preservation during Alpine reinstall (`Linux.java`).
- OpenCode double cleanup before reinstall (`Account.OC_REMOVE` & `OC_GLIBC`).
- LaTeX formula rendering in both `ChatActivity.java` and `Bubble.java` (`MathRender.track`).
- Android Keystore AES/GCM secret encryption (`Secrets.java`).
- 20-language localization including Arabic RTL (`values-ar`), French (`values-fr`), and Spanish (`values-es`).

### Blocked by Current Environment
- `./gradlew lint`, `./gradlew test`, `./gradlew assembleRelease`, and `adb logcat`: require JDK 17+, Gradle, and Android SDK (`platform-tools`, `build-tools 34+`, `platforms android-34`), which are not installed here.
- Pushing and creating GitHub release `v4.0.0` on `m777m44/MAHDI-ANDROID`: requires GitHub authentication as `m777m44` (current `gh` account `zxcvbnm0099` has read-only access).
