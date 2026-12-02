# mpod Android — delivery plan and quality baseline

Last updated: 2026-09-24 (repository cleanup, EPS-09 evidence synchronized, and verified baseline integration into main)

Current Android source baseline: `1.0.18 (19)`; standalone architecture (`mpoddy`) with Room local database, direct RSS/OPML engines, Smart Listening, and Jetpack DataStore preferences

## Current release closure — 2026-09-23

`MPOD-REL-02` is closed; the current task queue is empty. Source commit `eb34273be19fd4ce593f282ae458a6ef26129c8b` is pushed to `codex/qa-obvious-bugs`. Final APK identity, checks and limitations are in [`mpoddy-release-1.0.18-closure.md`](mpoddy-release-1.0.18-closure.md).

The agreed gate uses Pixel 9 API 37; private Room/files checks additionally used a Google APIs Pixel 7 API 37 / 16 KB AVD with the same release code. The user's later decision excludes physical-phone acceptance from this candidate's gate and supersedes the older physical-device prerequisites below. 178 JVM and 65 instrumentation tests passed, both lint variants have zero errors, and the committed release APK passed update/persistence smoke.

This closes the existing tested `1.0.18 (19)` candidate without a new version: only packaged Git revision metadata changed during final assembly. It does not change the versioning rule for future builds. Commit/push were explicitly authorized; no public release/deploy was performed. The historical broad release checklist below is not an additional active task list.

Repository maintenance on 2026-09-24: EPS-09 now references the completed storage/concurrency checks; generated build caches and the supplemental QA AVD were removed after preserving test reports. The final APK and QA evidence remain available. The owner authorized integration of the verified branch into `main`; this documentation-only change does not require repeating the completed application tests.

## Standalone source cleanup — 2026-09-24

Removed unused backend BuildConfig fields, obsolete API response/error/build-info code, old timestamp helpers, and Retrofit/Gson/logging dependencies. The redundant IP-specific network rules are gone; HTTP podcast support, active OkHttp/proxy wiring and legacy backup exclusions remain. Verification: 168 JVM tests, 12 targeted Android tests, both lint variants and release assembly passed; see [`mpoddy-legacy-cleanup-2026-09-24-report.md`](mpoddy-legacy-cleanup-2026-09-24-report.md). This source maintenance is newer than the accepted APK above; no new production handoff or phone installation was performed.

## Purpose

This is the living delivery document for the native Android application and the source of truth for product scope, decisions, verification policy, acceptance, and release readiness. The authoritative ordered queue of current open work, its active stage, and next executor live in [`docs/mpoddy-current-tasks.md`](mpoddy-current-tasks.md).

The complete functional scenario inventory and its verification status live in
[`docs/android-user-scenarios.md`](android-user-scenarios.md). This delivery plan defines sequencing and policy; the scenario map defines the complete user paths and expected results. A stage or feature status must not contradict a failed or open scenario row.

The document must be updated in the same commit as any change that alters a tracked status. A feature is not considered complete merely because its UI exists.

## Sources of truth

New decisions made in chat must be incorporated here in the same documentation stage. Use sources in this order:

1. Explicit decisions confirmed by the product owner in the Android project chat.
2. This living Android plan after it has been updated with those decisions.
3. The Android Figma screens and mobile components.
4. Standalone application requirements, local Room contracts, RSS/OPML standards, and Jetpack Media3 lifecycle.

If the sources disagree or required information is absent, stop and ask. Do not invent product behavior.

## Confirmed Android scope

| Area | Confirmed decision |
|---|---|
| Architecture | Standalone native Android podcast and audiobook player (`mpoddy`) without backend dependency |
| Distribution | APK, outside Google Play for the current scope |
| Minimum OS | Android 8.0+ (API 26) |
| UI language | English |
| Release package | One release APK with package `com.prod.mpod`; debug package `com.prod.mpod.test` |
| Local Database | Room database v3 (`MpodDatabase`) storing `podcasts`, `episodes`, `audiobooks`, `audiobook_tracks`, `audiobook_playlist_tracks`, and polymorphic `playlist_items` |
| Preferences | Jetpack DataStore (`AppSettingsDataStore`) for Theme, podcast & audiobook playback speeds (1.3x / 1.0x defaults), Auto refresh, and SOCKS5 proxy profiles |
| Feed & OPML Engines | Direct RSS 2.0 / Atom parser (`RssFeedParser`) and OPML import/export (`OpmlParser`) |
| Audiobook Engine | Standalone SAF scanner (`OpenDocumentTree` via direct `ContentResolver.query`) with natural sort, cover extraction, dynamic 2-track sliding window Media3 gapless playback, and strictly read-only asset guarantee |
| Network & Proxy | OkHttp with HTTP/HTTPS cleartext support (e.g. for Radio-T) and configurable Direct/SOCKS5 proxy (`ProxyHttpClientFactory`) supporting multiple saved profiles and credentials |
| Smart Listening | Fully automatic background downloading and cleanup through `SmartListeningManager`; strictly prohibited from deleting or modifying local audiobook files |
| Default start route | Podcasts (Subscriptions) |
| Primary navigation | Player (Home/Now playing), Podcasts, Abooks, Settings, Add |
| Mini-player | Floating compact pill player above bottom navigation on all screens except Player (Home); controls: -15s rewind, Play/Pause, +30s forward; background tap has no action; enabled by default via "Use mini player" switch in Settings (Figma `1264:6524`) |
| Theme | Follow system by default; Settings exposes Light/Dark/System switch backed by DataStore; audiobooks UI strictly conforms to `mpoddy dark mode` palette |
| Active item | Stored in Room database and restored without autoplay |
| Mark all listened | Executes immediately on local Room DB and updates playlist/queue atomically |
| Episode & Track actions | Player playlist, Podcasts, and Abooks track actions are inline / modal according to Figma mobile specs |
| Bottom sheets/modals | Bottom sheets for playback speed; Add podcast modal; Chapters modal (`1309:12489`); Go to time numeric input (`1346:15503`) |
| Design & Icons | Material 3 tokens, Hugeicons vector drawables, Figma mobile components, `mpoddy dark mode` palette |
| Player time labels & Seek | Left is elapsed position (tap opens Go to time dialog); right is remaining time; unified seek step is -15s / +30s across all media |

Delivery order decision confirmed on 2026-07-16: a complete, reliable working application takes priority over visual polish and extended accessibility work. Figma fine-tuning, exhaustive font/display scaling, TalkBack review, and performance profiling do not block the working test build unless they make a core action unreadable, unreachable, or unusable.

Figma references:

- Android screens: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=880-4200>
- Mobile components: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=700-4536>
- Current mobile screens page: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=27-2>
- Subscription episode item v2: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1213-4634>
- Player playlist item states: `playlistitem-playing`, `playlistitem-inqueue`, and `playlistitem-inqueue-downloaded` in the mobile screens page
- Podcast fallback artwork: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=757-6696>
- Audiobooks section ("for abooks"): <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1309-12604>
- Audiobooks mobile screen: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1304-10573>
- Audiobooks mobile chapters modal: <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1309-11982>
- Mobile Player (`Version=v2` podcasts & audiobooks): <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1019-4294> and <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1309-11249>
- Go to time numeric input (PlayerMobileTimeInput): <https://www.figma.com/design/3CmMv8wYlyNz9qDDdOd2Ka/mpod?node-id=1346-15503>

Icon-source decision confirmed on 2026-07-29: every Android UI icon must come from Hugeicons. Use the exact named asset from `@hugeicons/core-free-icons` or an exact Hugeicons export supplied through Figma; do not substitute Material Icons or a visually similar hand-authored icon. If the exact Hugeicons name or asset cannot be identified, implementation pauses for product-owner clarification. Branding, podcast artwork, and the approved fallback illustration are not UI icons.

## Status vocabulary

| Status | Meaning |
|---|---|
| Not started | No production implementation exists |
| Implemented | Production code exists, but required verification is incomplete |
| Verified | Required automated and manual checks passed against the local database, real feeds, and applicable Android devices |
| Accepted | Product owner checked the build and accepted the behavior |
| Deferred | The product owner explicitly removed the work from the current release scope pending redesign |
| Blocked | A named external dependency or unanswered product decision prevents progress |

Statuses are evidence-based. `Implemented` must never be used as a synonym for `Verified` or `Accepted`.

## Current standalone implementation baseline

The backend-client product was retired when the application became the standalone `mpoddy` player. The current baseline is local-first and is summarized below; detailed expected behavior and evidence status live in `docs/android-user-scenarios.md`.

| Area | Current architecture | Release focus |
|---|---|---|
| Startup | Opens directly into Subscriptions; no account, setup, session, or backend-availability gate | Empty/existing database startup and process recreation |
| Persistence | Room stores podcasts, episodes, playlist order, active episode, and playback position | Transaction integrity, migrations, backup/restore policy, and corruption recovery |
| Feed ingestion | Android fetches and parses RSS 2.0/Atom directly | Real-feed compatibility, malformed XML, redirects, dates, enclosures, and duplicates |
| OPML | Android imports and exports OPML locally through the system document provider | Size/read/write failures, partial import, duplicates, and lifecycle recovery |
| Subscriptions | Room Flow drives the library; refresh fetches feeds directly | Partial refresh failure, offline retention, large libraries, and artwork fallback |
| Playlist and player | Room owns queue order and active state; Media3 owns playback | Atomic reorder, lifecycle restoration, audio focus, noisy route, and error recovery |
| Smart Listening | Android automatically downloads eligible playlist episodes and owns their cleanup | Local playback, cleanup, interruption, and storage failures; no user configuration |
| Preferences | DataStore stores theme, playback speed, Auto refresh, and SOCKS5 proxy profiles | Immediate application, persistence, validation, and migration |
| Networking | OkHttp uses Direct or SOCKS5 mode (with saved profiles) for feeds, artwork, and media | HTTP/HTTPS feeds, proxy validation, timeouts, and recoverable network errors |
| UI | Compose/Material 3 using the approved Figma components and Hugeicons | Core usability first; visual and accessibility polish remain risk-based |

## Test baseline

The standalone baseline is protected by local unit tests, connected Android/Compose tests, Debug and Release lint, Android-test APK compilation, and minified Release assembly. Exact test counts are recorded in the verification report for the revision being handed off; historical backend-era counts are not used as the current baseline.

Current verified command set:

```bash
./gradlew testDebugUnitTest lintDebug lintRelease assembleDebug assembleDebugAndroidTest assembleRelease
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest
```

### VirtualBuddy VM ↔ Host Emulator setup

When developing inside the VirtualBuddy macOS VM while running the Android Emulator on the Mac host:

1. **On the Mac host** (start `adb` listening on all interfaces and launch the emulator in background/headless mode so it does not grab focus or block the terminal):
   ```bash
   killall -9 adb
   ~/Library/Android/sdk/platform-tools/adb -a -P 5037 start-server
   lsof -nP -iTCP:5037
   # Background with GUI window (logs to /tmp/emulator.log):
   nohup ~/Library/Android/sdk/emulator/emulator -avd Nexus_5 >/tmp/emulator.log 2>&1 &
   # Or completely headless (for automated E2E runs):
   nohup ~/Library/Android/sdk/emulator/emulator -avd Nexus_5 -no-window -no-audio >/tmp/emulator.log 2>&1 &
   ```
2. **Inside the VM** (point `adb` at the host gateway socket and use `./scripts/run-emulator-tests.sh`, since AGP `ddmlib` for `connectedDebugAndroidTest` only checks `127.0.0.1:5037`):
   ```bash
   git config core.hooksPath .githooks   # enable standard git pre-push guardrail once per clone
   export ADB_SERVER_SOCKET=tcp:192.168.64.1:5037
   adb devices -l
   ./scripts/run-emulator-tests.sh --baseline   # or ./scripts/run-emulator-tests.sh for full unfiltered suite
   ```
   *(Note: `ANDROID_ADB_SERVER_HOST` is ignored by newer `adb` builds; use `ADB_SERVER_SOCKET=tcp:192.168.64.1:5037`. The `.githooks/pre-push` script checks a local `.git/.mpod_e2e_verified` stamp as a practical guardrail against accidental unverified pushes, not as cryptographic enforcement.)*

GitHub uses one release workflow on pushes to `main`/`master` and manual dispatch. It runs under JetBrains Runtime 21, executes the unit suite, compiles the Android-test APK, runs Debug/Release lint, and only then assembles and uploads the Release APK. Product version values come from `app/build.gradle.kts`; GitHub run numbers do not override `versionName` or `versionCode`. Connected device tests remain an explicit local/manual gate because the separate emulator workflow was removed by product-owner decision on 2026-07-28.

### Versioning policy

- The checked-in `versionName` and `versionCode` in `app/build.gradle.kts` are authoritative for local and GitHub release builds; command-line or CI overrides are not used.
- Every production APK installed for product-owner testing or handed off as a new build receives a new patch `versionName`.
- `versionCode` increases by exactly one for every such build and is never reused, even when the preceding APK was not publicly released.
- A version bump is committed with the changes included in that APK, so an installed version can be traced to one source revision.
- Current build: `1.0.50 (51)`.

### Current active backlog

The authoritative prioritized backlog is [`docs/mpoddy-current-tasks.md`](mpoddy-current-tasks.md). Keep task order, active executor, acceptance criteria, and rejected findings there instead of duplicating them in this delivery history.

Standing release-wide work that remains after the ordered task pool:

- Produce a fresh standalone release baseline; the historical backend-client acceptance APK and checksum are not valid evidence for `mpoddy`.
- Re-run the complete standalone regression gate and record exact unit/connected counts for the current revision.
- Perform emulator and physical-device acceptance for local persistence, real RSS/Atom feeds, Smart Listening downloads, proxy modes, Media3 lifecycle, and process recreation.
- Record any Room migration/backup, device-storage, or feed-compatibility limitations discovered during acceptance.
- Keep production HTTP request logging disabled; Debug may retain scoped request logging.

## Risk-based regression policy

Quality checks should be proportional to regression risk so accepted work is not repeatedly re-tested without reason.

- Always run the complete unit, lint, and build suite for code changes.
- Run connected UI tests affected by the change; run the complete connected suite before an APK handoff, stage acceptance, or release candidate.
- Deeply re-test every changed flow and its direct dependencies, including Room, filesystem, feed, and playback state transitions.
- Always re-test P0/P1 paths affected by shared navigation, networking, persistence, downloads, playback, theme, or reusable UI components.
- Keep already accepted, unchanged, low-risk flows on a short smoke checklist instead of repeating their full manual matrix.
- Re-open a previously accepted flow only when a dependency changed, an automated test failed, a regression was reported, or release-candidate validation requires it.
- Use the emulator for repeatable UI and lifecycle checks. Use the physical phone for device-sensitive behavior and the final production smoke pass.
- Record reused evidence and the reason a full manual re-test was not required; never claim a scenario was re-tested when it was only inherited from the accepted baseline.

## Functional definition of done

A feature may move to `Verified` only when all applicable items pass:

1. Expected behavior is documented or explicitly confirmed.
2. The complete user action reaches the expected Room, filesystem, DataStore, and/or Media3 state, not merely a callback or mocked UI state.
3. Success, loading, empty, disabled, retry, and failure states required by the flow are usable and truthful.
4. Unit tests cover business/state transformations and Compose/UI tests cover user-visible dispatch and reconciliation.
5. Real RSS/Atom feeds, local files, and configured proxy modes are checked when the feature depends on them.
6. The complete local unit, lint, assemble, and connected-test suite passes.
7. The changed flow is checked end-to-end on the Pixel 9 emulator.
8. Device-sensitive behavior is checked on the physical Android phone before release acceptance.
9. Version is bumped for an installable handoff build; only scoped files are committed and pushed.
10. The product owner receives the version, commit, checks actually performed, and known limitations, then accepts or rejects the stage.

Visual similarity alone, a parser contract test alone, or a button callback test alone is not sufficient evidence that a feature works.

## Historical backend-client delivery stages (retired)

The following Stage 0–6 record is retained only as product history. It describes the former Go-backend client and must not be used as the current `mpoddy` implementation plan, backlog, verification baseline, or release procedure.

<details>
<summary>Show retired Stage 0–6 history</summary>

Each stage ends with: verification, documentation update, version bump when an APK is handed off, one scoped commit, push, report, and a stop for product-owner approval.

### Stage 0 — Living plan and baseline

Goal: establish this document and stop treating implementation presence as completion.

Deliverables:

- Product/status/test matrices.
- Definition of done.
- Prioritized stage sequence.
- Explicit documentation conflicts and unanswered decisions.

Exit criterion: completed — the product owner accepted the plan structure and `1.0.4 (5)` baseline on 2026-07-15.

### Stage 1 — Full audit and defect backlog

Goal: produce an evidence-backed audit of the current APK without implementing unrelated fixes.

Scope:

- Compare every Android screen and state with Figma.
- Trace every visible action to ViewModel/API/service behavior.
- Check parent API documentation against Android DTOs and calls.
- Apply the risk-based regression policy: deep-check unknown, changed, shared, and P0/P1 paths; use smoke checks for accepted unchanged flows.
- Classify findings as P0–P3 with reproduction, expected result, actual result, affected code, and missing test.
- Mark the feature matrix with verified evidence rather than assumptions.

Audit result: completed and accepted by the product owner on 2026-07-15 and recorded in
[`docs/android-stage-1-audit.md`](android-stage-1-audit.md). The accepted backlog has
no P0 items, four P1 items, four P2 items, and two P3 maintenance items.

Verification evidence:

- Unit tests, lint, debug APK, and Android-test APK: passed.
- Connected Pixel 9 suite: 13/13 passed.
- Main light-theme screens checked on the emulator against Figma.
- Test APK `1.0.4 (5)` and system dark mode confirmed on the physical phone; a new interactive phone pass was blocked by the device lock and was not claimed as completed.

Confirmed implementation decisions:

- Backend unavailable: dedicated state with a `Retry` action.
- Playback writes: Android durably retains the latest active episode and speed plus one coalesced update per episode. Completion cannot be replaced by later progress; `didSeek` remains set until acknowledgement. Network errors, HTTP 401/408/409/425/429, and 5xx retry with a 1/2/5/15/30-second capped backoff; semantic 4xx failures are discarded. Pending mutations survive process restart, are excluded from Android backup/device transfer, and are removed only after 2xx or a permanent client error.
- Mark all listened: backend-owned `POST /api/podcasts/{podcastId}/mark-all-listened`; atomic DB updates, idempotent `markedEpisodes` response, and explicitly separate filesystem cleanup/reconcile semantics.
- OPML import: 5 MB (`5,000,000` bytes) maximum enforced by both Android and backend; oversized requests return HTTP 413 with `OPML_TOO_LARGE`.

Exit criterion: completed — the product owner accepted the prioritized backlog and the required implementation decisions on 2026-07-15.

### Stage 2 — Critical functional completeness

Goal: eliminate agreed P0/P1 functional defects.

Expected focus, subject to the Stage 1 backlog:

- Playback lifecycle and backend synchronization.
- Destructive action and download/file-lifecycle correctness.
- Auth/session failure recovery.
- Data-contract mismatches and state reconciliation.

Exit criterion: no open P0/P1 functional defects in the agreed MVP scope.

Progress:

- Stage 2.1 completed in test build `1.0.5 (6)`: A-01 Refresh all now polls `GET /api/jobs/status` every three seconds, keeps the refreshing state active through the backend job, reloads subscriptions only after completion, and displays backend `lastError` on failure. Temporary status-request failures are retried, matching the established web behavior.
- Evidence: 47 unit tests, lint/build gate, 13/13 connected Pixel 9 tests, real test-backend `running → completed` check, empty crash log, and installation on the physical phone.
- Stage 2.2 completed in test build `1.0.6 (7)`: A-02 no longer maps an unavailable backend to Login. Cold start and failed logout use a dedicated web-aligned `mpod is not reachable` state with `Retry`; HTTP 401 remains the explicit unauthenticated outcome.
- Evidence: 51 unit tests, lint/build gate, 14/14 connected Pixel 9 tests, package-isolated offline cold start with a valid stored session, successful Retry restoration directly to Subscriptions, and an empty AndroidRuntime crash log.
- Stage 2.3 completed in test build `1.0.7 (8)`: A-03 keeps backup enabled for non-sensitive preferences while excluding `CookiePrefs.xml` from legacy backup, cloud backup, and device transfer.
- Evidence: 51 unit tests, lint/build gate, 16/16 connected Pixel 9 tests including direct parsing of both packaged backup-rule resources, cleared app-data launch to Login with no `CookiePrefs.xml`, and an empty crash buffer. Physical-phone validation remains intentionally deferred to the final stage by product-owner decision.
- Stage 2.4 completed in test build `1.0.8 (9)`: A-04 routes active episode, progress/seek/completion, and playback-speed writes through a persistent retry manager. Pending state is coalesced without losing completion or seek semantics, replayed after process restart, reconciled before queue restoration, and excluded from backup/device transfer.
- Evidence: 59 unit tests, lint/build gate, 17/17 connected Pixel 9 tests, plus real test-backend offline/process-stop/reconnect checks for seek progress, speed, and active playback. Each mutation existed on disk before process stop, cleared after successful retry, restored the confirmed UI state without autoplay, and produced no crash. Completion retry/fallback is unit-covered; the expanded Media3 completion/auto-next device matrix remains Stage 3 work.
- Stage 2.5 / A-05 completed in test build `1.0.9 (10)`: Settings retains the backend-confirmed refresh time or proxy value when the follow-up Settings/Scheduler/Proxy reload fails, clears the saving state, and reports that the save succeeded but status refresh failed. Follow-up status endpoints now require successful HTTP responses instead of silently treating failures as empty status.
- Evidence: 61 unit tests including confirmed-save/reload-failure and successful-reload paths, lint/build gate, and 17/17 connected Pixel 9 regression tests.
- Stage 2.6 / A-06 completed in test build `1.0.10 (11)`: Mark all listened now sends one `POST /api/podcasts/{podcastId}/mark-all-listened`, accepts the backend-owned `markedEpisodes` result, invalidates playback only after success, reloads authoritative subscriptions, and restores only the target optimistic podcast on failure. The former concurrent per-episode PATCH batching was removed.
- Evidence: 66 unit tests covering success, idempotent zero, backend error, transport failure, and scoped rollback; lint/build gate; 17/17 connected Pixel 9 tests; and a real temporary one-episode RSS fixture. Android marked the episode listened, backend removed it from playlist and cleared it from active playback, a repeated request returned `markedEpisodes: 0`, Planet Money state remained intact, and the fixture was removed after verification.

Stage 2 exit criterion: completed on 2026-07-16. All audited Stage 2 defects A-01 through A-06 are resolved and verified; no P0/P1 functional defect from the agreed Stage 1 backlog remains open. Physical-phone final validation remains deferred to the final release stage by product-owner decision.

### Stage 3 — Automated regression coverage

Goal: make critical user flows repeatable and prevent recurrence of accepted defects.

Minimum critical flows:

- Setup, login, session restore, logout.
- Add RSS, duplicate/invalid RSS, OPML import/export.
- Refresh one/all, filter subscriptions, artwork fallback.
- Add/remove playlist, reorder, mark listened/unlistened, mark all listened.
- Show notes, download success/failure.
- Active episode restore, play/pause, seek, speed, progress sync, completion/next episode.
- Settings save/reload, proxy states, themes.

Also add CI for unit tests, lint, and debug assembly. Connected tests may use a separate emulator job if runtime constraints require it.

Progress:

- Stage 3.1 / A-07 completed: OPML imports no longer allocate the selected document with `readBytes()`. Android rejects known files over `5,000,000` bytes before the request, enforces the same limit while streaming when provider metadata is absent or incorrect, and distinguishes size and provider-read failures in the UI. Unit coverage includes the exact limit, known and streaming over-limit paths, provider-open failure, and provider-read failure; the final Stage 3 gate passes.
- Stage 3.2 / A-08 completed: GitHub Actions runs unit tests, Android lint, debug APK assembly, and Android-test APK assembly on every push and pull request. Pull requests and manual dispatch additionally run the connected suite on an Android 14 Google APIs emulator. Reports are retained as workflow artifacts. The first upstream push run (`29487361492`) completed successfully on commit `1da88a1`; its connected job was correctly skipped by the push cadence.
- Stage 3.3 completed: repeatable API-contract coverage now pins session/login/register/logout, RSS add, streaming OPML import/export, Settings PATCH fields, proxy status, and scheduler status endpoints. Connected Compose coverage verifies login/setup credential dispatch, authentication loading/error UI, RSS validation and trimming, OPML mode/error/loading actions, Settings refresh save, proxy, export, logout, loading, and backend-error states. The Pixel 9 connected suite passes 27/27 tests.
- Stage 3.4 completed: API-contract tests pin podcast refresh/unsubscribe/mark-all, playlist read/add/remove/reorder, and episode read/listened/download requests. Connected UI coverage now dispatches Home playback/seek/speed/notes and playlist removal; Subscriptions add/remove playlist, listened/unlistened, download, unsubscribe/Undo, load retry, download-error dismissal, and both empty-library add paths. The Pixel 9 connected suite passes 36/36 tests. Backend filesystem download lifecycle and long-press queue dragging remain explicit manual release checks.
- Stage 3.5 completed: playback contract coverage pins queue load, active episode, progress, seek, completion, and speed writes. Unit coverage now includes every supported playback speed, invalid-speed rejection, initial and changed queue reconciliation, completion fallback, missing fallback behavior, delayed-completion auto-next, and protection against a late retry hijacking newer playback. Real audio focus, noisy-route handling, Bluetooth/headset interruption, audio-network loss, and OS service/process termination remain device-only release checks; the final Stage 3 gate passes.

Critical regression matrix:

| Flow | Automated evidence | Required manual release check |
|---|---|---|
| Setup, login, session restore, logout | Auth API contract, launch-state unit matrix, Login/Setup/Retry Compose tests | Expired-cookie recovery and real logout success/failure across process restart |
| RSS add and validation | URL validation/dispatch UI tests and exact create-podcast request contract | Real valid, duplicate, malformed, unreachable, and slow feed fixture |
| OPML import/export | Exact-limit/over-limit/provider-read unit tests, streaming multipart contract, modal and Settings UI tests | Android document-picker cancel/permission/reopen, real import result, exported file contents |
| Refresh, filtering, artwork | Refresh job unit matrix, visibility and fallback UI tests, refresh API contracts | Failed/stuck backend job and successful artwork loading/cache across multiple hosts |
| Playlist and destructive actions | Add/remove/reorder/listened/mark-all API and state tests plus Home/Subscriptions UI dispatch | Background/process lifecycle during reorder, mutations, and unsubscribe Undo |
| Show notes and download | Show-notes data/UI tests, download endpoint and failure-banner UI tests | Real download success/failure/cancel, server file cleanup, listened cleanup, playback from downloaded file |
| Playback and synchronization | Queue/active/progress/seek/completion/speed contracts, retry persistence/coalescing, completion/next decisions, Home control UI | Real audio completion/auto-next, focus/noisy route, Bluetooth/headset, audio-network loss, service/process kill |
| Settings, proxy and theme | Save/reload unit tests, Settings contracts, proxy/theme/time UI tests | 12/24-hour picker, proxy off/running/error against backend, final light/dark screen audit |

The manual column is the written release checklist for scenarios that depend on Android system services, external document providers, backend filesystem state, real audio delivery, or timed lifecycle behavior. These checks are not claimed as automated and remain mandatory in their assigned later stage.

- Stage 3.6 completed: the complete local gate and Pixel 9 connected suite pass after removing the unused Room stack and generated template tests (A-10). Test build `1.0.11 (12)` contains 85 product unit tests and 35 connected product tests. The first upstream CI quality gate also passes.

Stage 3 exit criterion: completed on 2026-07-16. Automated coverage protects the known contracts and state transformations, but it does not replace the end-to-end functional checks assigned to Stage 4.

### Stage 4 — Complete the working application

Goal: prove and fix every core user scenario end-to-end against the test backend before spending more time on polish. The authoritative inventory is now [`docs/android-user-scenarios.md`](android-user-scenarios.md); the numbered list below is a grouping summary, not a substitute for the individual scenarios.

Required scope:

1. **Session and startup** — setup, login, valid-session restore, expired session, logout success/failure, unavailable backend, Retry, and process restart.
2. **Subscriptions** — real RSS add including duplicate/invalid/unreachable feeds; refresh one/all through backend completion/failure; show-all/unlistened; artwork success/fallback; unsubscribe plus Undo and final backend state.
3. **Episodes and playlist** — add/remove playlist, reorder with the real gesture and backend result, mark listened/unlistened, mark all listened including playlist/active cleanup, show notes, and truthful error rollback.
4. **Playback** — active episode restore without autoplay, play/pause, seek, speed, progress persistence, completion and automatic next episode, queue reconciliation, and recovery after a failed write.
5. **Downloads** — real download success/failure, server file state, playback from the downloaded episode, and cleanup after listened/removal lifecycle actions.
6. **Import/export** — real OPML import/export through Android document providers, exact exported contents, cancel/error/oversize cases.
7. **Settings** — refresh time save, proxy on/off/running/error, theme persistence, and logout using authoritative backend results.
8. **Application states** — usable loading, empty, disabled, retry, and backend-error behavior for every core screen. A visual defect is fixed here only when it prevents or misrepresents a core action.

Progress:

- Stage 4.1 session/startup completed on 2026-07-16. The Pixel 9 was exercised against the real test backend through valid-session cold restore, authoritative logout with an empty persisted cookie store, rejected credentials with the backend error, successful login, process restart, offline cold start with the unavailable state, network restoration plus Retry directly to Subscriptions, and a server-invalidated previously stored cookie resolving to Login rather than the offline state. The test session was restored after the check and the crash buffer was empty.
- Initial setup was not destructively recreated on the shared test backend. The backend's isolated router tests cover `setupRequired → register → authenticated` and rejection of a second setup; Android API-contract and Compose tests cover the corresponding request and credential dispatch.
- The first full connected gate exposed seven stale selectors left behind by the earlier accessibility-label change. They were updated to target the current descriptive player and episode actions. The final gate passes with 88 unit tests, lint, both debug APK assemblies, and 38/38 connected tests.
- Stage 4.2 subscriptions/RSS completed on 2026-07-16 against the real test backend and a temporary local RSS fixture. Android accepted a valid feed, rejected the duplicate, rejected an `ftp` URL before dispatch, and surfaced `Failed to fetch feed` for an unreachable HTTP feed. Refresh-all completed; individual refresh was verified through success, a deliberately unavailable feed, visible podcast/banner error, and successful `Try again` recovery. Show-all/unlistened toggled correctly. A missing image rendered the approved fallback, while a valid local PNG reached the ordinary loaded-cover state.
- Unsubscribe was verified in both authoritative outcomes: Undo inside the countdown preserved the fixture in UI and backend, while a second attempt without Undo removed only that fixture after the 15-second window. All temporary podcasts and the fixture server were removed after the check. No application defect or production-code change was required; the existing API-contract, ViewModel, and connected UI coverage remains the repeatable regression evidence for these paths.
- Stage 4.3 episodes/playlist completed on 2026-07-16 with a temporary three-episode podcast while preserving the user's Planet Money state. Show notes rendered the RSS description. UI actions added three episodes and backend returned the exact queue order; listened/unlistened transitions were authoritative, marking listened removed the affected playlist row, and returning it to unlistened did not silently re-add it. Home removal deleted only the selected row. A real long-press drag changed backend order, while the same drag offline restored the prior UI order and showed `Could not reorder playlist.` An offline Add to playlist likewise restored `3 / 0 episodes`, showed the scoped error, and left backend unchanged.
- Mark all listened set all three fixture episodes listened, removed the remaining fixture playlist row, and left the unrelated active episode and original playlist `[9, 1]` intact. The fixture podcast and server were removed afterward. No application-code change was required, so the accepted 88-unit/lint/assemble/38-connected gate from Stage 4.1 is reused under the risk-based regression policy rather than rerun for a documentation-only commit.
- Stage 4.4 playback completed on 2026-07-16 with authenticated local MP3 fixtures. A force-stop restored backend active episode A at `0:00` with `Play`, proving no autoplay. Play/Pause states and progress were real; a 30-second episode paused at 3 seconds persisted `positionSeconds: 3` while remaining active and unlistened. Rewind updated the local player to zero while the backend correctly retained 3 under its documented rule that backward changes under 30 seconds are ignored. Forward 15 reached the exact completion boundary, removed the finished episode, selected the eligible backend fallback at zero, and did not autoplay. Speed restoration was exercised at 0.5x, 1x, and the original 2x.
- Under the backend contract in force during Stage 4.4, natural completion of a 4-second A transitioned automatically to the queued 30-second B, which was observed playing at `0:02 / 0:28` with `Pause`. A pause or seek inside the then-current 15-second completion window removed/cleared the episode server-side while Android kept showing it, so Android temporarily mirrored that boundary. Backend commit `6c0ce47` later removed this behavior; the threshold code and tests described by this historical paragraph no longer exist.
- The durable failed-write/process-stop recovery evidence from Stage 2.4 remains applicable because this change did not alter the persistent retry store or transport; its retry/coalescing tests passed in the full gate. All temporary podcasts/media were removed and backend state was restored to active `9`, playlist `[9, 1]`, speed `Speed 2x`. Final evidence: 91 unit tests, lint, both debug APK assemblies, and 38/38 connected Pixel 9 tests.
- Stage 4.4 was reopened after the product owner reported that the visible progress track did not seek. The track had only display semantics and no gesture or Media3 absolute-seek path; the earlier verification covered the ±10/15-second buttons but incorrectly described that as complete seek coverage. The unchanged Figma track now supports both tap and horizontal drag, exposes an adjustable progress semantic action, and dispatches an absolute position to Media3. A Compose test performs a real tap at 75% and a real drag from 20% to 60%. On the Pixel 9, an actual Planet Money episode moved from `0:52` to `16:57` by tap and then to `11:17` by drag; the backend authoritatively stored `positionSeconds: 677`. The test state was restored to `0:51`/`positionSeconds: 51`, the crash buffer was empty, and the revised full gate passes with 91 unit tests, lint, both debug APK assemblies, and 39/39 connected tests.

Process correction recorded on 2026-07-19: earlier work grouped checks by technical feature and sometimes treated callback, contract, or partial manual evidence as proof of a complete user path. From this point, existing results are baseline evidence only. Each scenario is traced from the real gesture through visible state to authoritative backend/Media3 state and applicable failure recovery before it can be marked `Verified`.

The first evidence reconciliation is recorded in the scenario-map verification ledger. Only rows whose complete required evidence is explicitly present in Stages 4.1–4.4 were promoted to `Verified`; partially covered rows remain `Specified`. New shared-client, offline-completion, download-serialization, and explicit timeout scenarios remain to be executed.

Scenario wave 1 completed on 2026-07-19 for the evidence that can be safely produced without resetting or interrupting the shared backend. `APP-05` and `NAV-01`–`NAV-05` are Verified. Login/Setup now reject blank credentials inside the screen before dispatch and preserve their entered state through Compose recreation; unit/connected tests protect logout outcome decisions, isolated `setupRequired → register`, failed logout recovery, and all bottom-nav destinations. Pixel 9 real-backend checks covered login to the default Subscriptions destination, Home/Settings/Add, modal Back, background restore, and process recreation without duplicate screens.

`APP-03`, `APP-04`, and `APP-12` intentionally remained Specified after wave 1. Their partial automated evidence passed, but a complete result required safely isolated application/backend routing for first setup plus the final production/device backup smoke check. `APP-11` also had only partial failed-logout evidence at that point and was subsequently completed in wave 14. The shared `5051` state was not reset or interrupted to manufacture wave-1 evidence. Full gate: 94 unit tests, 44/44 connected tests, debug/release lint, debug/test assemblies, and minified release assembly. Lint was run sequentially after release generation because a combined parallel Gradle invocation hit an Android Lint/Hilt generated-source race; the sequential lint checks passed.

Scenario wave 2 completed on 2026-07-19. `ADD-01` and `ADD-06`–`ADD-12` are Verified. Android now preserves picker cancellation as a no-op, consumes the backend OPML result instead of discarding it, keeps the modal open for exact imported/skipped counts, and blocks every competing close/mode/file/submit action while a request is pending. The ViewModel independently rejects duplicate submissions. Real `5051` checks covered a mixed valid/unavailable OPML (`1 / 1`), repeat import (`0 / 2`), 5,000,001-byte local rejection, invalid-OPML error and successful retry, library refresh, a five-second RSS request with double-tap plus background/restore, and process loss while the picker was open without false import. Temporary subscriptions were removed. Full gate: 94 unit tests, 48/48 connected tests, debug/release lint, debug/test assemblies, and minified release assembly.

Scenario wave 3 completed on 2026-07-19 for `SUB-13` and `SUB-15`–`SUB-17`. A real slow Refresh all exposed that an `ON_RESUME` reload replaced `isRefreshingAll` and other mutation guards with default values, making a still-running backend job appear finished and repeatable. Reload reconciliation now preserves refresh, episode, mark-all, and unsubscribe guards until their owning operation finishes. A failed final unsubscribe also exposed that `Try again` incorrectly launched Refresh all; the failure now records its podcast and Retry immediately repeats DELETE. The real connectivity-interruption check kept the temporary podcast visible after failure and removed only it after Retry. `SUB-01`–`SUB-04`, `SUB-12`, and `SUB-14` retain partial automation but remain Specified because their complete `5051` evidence requires isolated empty/failing endpoint state rather than destructive changes to the shared Planet Money library. Full gate: 95 unit tests, 53/53 connected tests, debug/release lint, debug/test assemblies, and minified release assembly.

Scenario wave 4 completed on 2026-07-19 for `EPS-05`–`EPS-08`, `EPS-10`, `EPS-12`–`EPS-13`, `HOM-01`, `HOM-03`, `HOM-06`–`HOM-07`, and `HOM-11`. The Pixel 9 and real `5051` backend covered queue-row playback with matching MediaSession/backend active state, exact Play/Pause + Remove menu contents, active removal without a stale card, listened/unlistened cleanup, offline optimistic rollback, failed Mark all followed by an exact successful Retry, truthful absent notes, and a URL dispatched to Chrome. Home now exposes a real load Retry; successful lifecycle reloads also invalidate the service queue, while in-flight action guards survive reload and block duplicate mutations. Live external queue clearing produced the distinct `Playlist is empty` state, then the original Planet Money order `[16, 18, 26]` was restored. Failure testing exposed that episode-action Retry also incorrectly fell through to Refresh all; add/remove/listened/unlistened failures now retain and repeat the exact mutation, while a successful authoritative reload clears obsolete retry state. Temporary podcasts were deleted and the shared library/queue were verified restored. `HOM-02` remains Specified with Compose evidence only because verifying a zero-subscription backend would require deleting the shared Planet Money subscription; `HOM-10` retains contract and real reconciliation evidence but remains Specified until its required background/foreground conflict path is executed. Full gate: 99 unit tests, 63/63 connected tests, debug/release lint, debug/test assemblies, and minified release assembly. The scenario map is now 64/130 Verified (49%).

Scenario wave 5 completed on 2026-07-19 for `SET-01`–`SET-09`. Settings now loads the shared settings document, scheduler status, and proxy status concurrently while exposing independent refresh/proxy loading and failure states; Theme, Export, Session, and build information never disappear behind a backend failure, and no Retry button was added. Returning to the saved Settings destination performs a fresh authoritative reload without duplicating the initial request. Save time is inactive until the selected value differs, a failed write retains the confirmed value and can repeat the exact save, and a successful PATCH survives a failed scheduler reload with a distinct confirmation/status error. Unconfigured proxy state cannot render as enabled; off, running with IP/Geo, unknown, and error states are explicit. Pixel 9 instrumentation covered the complete failure/status matrix. Against real `5051`, the Material 12-hour picker cancel preserved `04:00`, UI save persisted exact `04:05`, proxy toggled `on → off → on` with matching backend/status, and re-entering Settings reloaded the externally restored `04:00`. Original backend state was restored and the crash buffer was empty. Full gate: 97 unit tests, 74/74 connected tests, debug/release lint, debug APK, and minified release APK. The scenario map is now 73/130 Verified (56%).

Scenario wave 6 completed on 2026-07-19 for `SET-12`–`SET-15`; `SET-10`–`SET-11` retain only partial emulator evidence until the final physical-device pass. Live DocumentsUI testing exposed two real export defects: `text/xml` renamed the requested file to `mpod-subscriptions.opml.xml`, and the Settings `ON_RESUME` reload could overwrite a completed export with stale `Exporting` state. Android now declares `text/x-opml` and serializes Settings reload/save/export operations; duplicate export dispatch is independently blocked. Instrumentation covers picker cancellation, exact backend bytes, structured HTTP failure without touching existing destination content, destination write failure, duplicate submission, and the export/resume race. The real `5051` flow saved `mpod-subscriptions.opml`; its 269 bytes matched the authenticated backend response and parsed as XML. Build information now shows app version/code, Test or Production, package ID, hardcoded server address, and backend commit. The test APK visibly reported `com.prod.mpod.test`/`5051`; production mapping is unit-tested and the minified release APK compiled/installed and reached Login on `5050`, while `t/123` was correctly not used to create or alter a production account after authentication was rejected. Pixel 9 emulator evidence also confirmed first-install System/Dark plus persisted explicit Light/Dark, then restored system Light and cleared test data. Full gate: 99 unit tests, 81/81 connected tests, debug/release lint, debug APK, and minified release APK. The scenario map is now 77/130 Verified (59%).

Scenario wave 7 completed on 2026-07-21 for `HOM-10` and `SYN-01`–`SYN-04`. A real multi-client pass against `5051` exposed that successful Subscriptions lifecycle reloads did not invalidate shared playback state and that queue reconciliation never reloaded backend playback speed. Successful Home or Subscriptions reconciliation now reloads backend speed and queue together; a pending local speed write remains protected from a stale server read. Pixel 9 kept episode 16 playing while an inactive-client reorder `[16,18,26] → [18,16,26]` and speed `1.3x → 1.5x` were applied on foreground. A second foreground-only external change to `[18,26,16]` and `2x` did not interrupt playback or apply during an eight-second no-event interval; entering Subscriptions then applied both and preserved the still-valid active episode. Finally, marking active episode 16 listened while Android was inactive produced backend queue `[18,26]` with null active; foreground reconciliation selected episode 18 paused, with no stale row or autoplay. The original queue, null active, `1.3x`, listened state, and position 51 were restored. Full gate: 101 unit tests, 82/82 connected tests, debug/release lint, debug APK, and minified release APK. The scenario map is now 82/130 Verified (63%).

Scenario wave 8 completed on 2026-07-21 for the contract then in force for `PLY-11`, `PLY-13`, and `PLY-19`; `PLY-09` still required its later physical-phone pass. A temporary authenticated 20/60/20-second MP3 podcast exercised online auto-next, final-item completion, and app-only network denial. During the outage, B was already playing from buffer while backend still reported active A and A's explicit completed update was durable in `PendingPlaybackSync`; after recovery it could not hijack B. Completing sole C exposed and fixed a separate stale-Home defect, and Home immediately showed `Playlist is empty`. The old paused-threshold reconciliation details from this wave were removed after backend commit `6c0ce47`; delayed explicit-completion persistence and non-hijacking evidence remain applicable. Full historical gate: 103 unit tests, 83/83 connected tests, debug/release lint, debug APK, and minified release APK.

Scenario wave 9 completed on 2026-07-22 for `REL-03`. Android now handles a `401` from any authenticated action as an application-wide session expiry: the persistent cookie is cleared, playback is stopped, and the authenticated navigation shell is replaced by Login. Login/register rejection remains an ordinary credential error and does not masquerade as expiry. On Pixel 9 against real `5051`, the backend invalidated an already persisted app session while Settings stayed open; attempting to save `04:05` opened Login, emptied `CookiePrefs`, and an independent authenticated request confirmed the backend value remained `04:00`. Re-login succeeded and the crash buffer was empty. The core OkHttp client also now has a single 30-second call deadline with matching connect/read/write limits. A controlled delayed-save test proves timeout termination, duplicate blocking, unchanged confirmed state, and recovery, but `REL-13` remains Specified until a real slow `5051` path can be exercised without disrupting the shared backend. Full gate: 105 unit tests, 87/87 connected tests, debug/release lint, debug APK, and minified release APK. After removing three non-PRD release-process scenarios, the current map is 86/127 Verified (68%).

Scenario wave 10 completed on 2026-07-22 for `REL-04` and `REL-05`; `REL-13` retains partial controlled evidence. Android previously accepted missing response roots and, in several mutation paths, treated an empty `2xx` as confirmation. Response models now preserve the difference between missing and valid empty data. Startup, Home, Subscriptions, Settings, OPML import, playback queue reconciliation, and active/progress/speed synchronization reject malformed success payloads without crashing, clearing valid state, or inventing success. Settings blocks duplicate saves synchronously, so two taps cannot enter the serialized queue before Compose reflects loading. On Pixel 9, an isolated QA proxy produced a structured `503` whose exact message was shown, then a malformed `200` whose null podcasts root produced the stable screen-specific error; Retry recovered the real Home queue without a restart or shared-backend mutation. Existing real offline, slow-operation, foreground, and playback-outage evidence was reconciled with the controlled timeout/retry coverage for `REL-05`. The attempted manual 30-second proxy timeout was discarded because the emulator stopped sending requests through the proxy after restart; it is not presented as passed evidence, so `REL-13` remains Specified. Full gate: 109 unit tests, 91/91 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 88/127 Verified (69%).

Scenario wave 11 completed on 2026-07-22 for `REL-01`, `REL-02`, and `REL-06`. Audit exposed a repeated dispatch race: several entry points checked a Compose/ViewModel busy flag, then set it only inside a newly launched coroutine, allowing two immediate calls before the first coroutine ran. Login/register, Add podcast/OPML, refresh-all/per-podcast refresh, unsubscribe, Mark all listened, and Home reorder now claim their guard synchronously; tests call each operation twice without waiting for recomposition and prove one backend request. Add podcast mode and RSS draft moved from dialog-local state into an activity-scoped ViewModel backed by `SavedStateHandle`; Settings time draft and open TimePicker now use saveable state. On Pixel 9 with the current `com.prod.mpod.test` APK, RSS text and OPML mode survived real rotation, the open TimePicker stayed open without saving, and no crash occurred. A real Planet Money unsubscribe was force-stopped while Undo showed `13 sec`; after waiting past the original deadline and relaunching, the backend-authoritative screen still showed `1 podcast`, no stale Undo, and no deletion. A legacy `com.example.mpod` package was initially launched during QA; every observation from that unrelated APK was discarded and all acceptance evidence was repeated on the correct package. Full gate: 109 unit tests, 99/99 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 91/127 Verified (72%).

Scenario wave 12 completed on 2026-07-22 for `PLY-05`, with emulator evidence added but physical-phone acceptance still pending for `PLY-01`, `PLY-02`, and `PLY-04`. Real Planet Money Play/Pause/resume and authoritative position updates passed on the current test APK. The required gesture audit found a functional drag defect: `PlayerView` sent `onSeekTo` for the initial touch and every pointer movement, producing a serialized burst of playback writes; the UI reached the selected position while backend could retain a stale intermediate value. Drag now has a local preview and dispatches only the final position after release, while tap also dispatches once. Connected tests assert the single-call contract. On Pixel 9 a tap stored `1283`, then a backward drag stored the final `684`; before the fix the same drag left the prior backend position. Rewind 10 from backend `51` correctly displayed local `41`, backend retained `51` under its sub-30-second rule, and force-stop/relaunch restored `51` without autoplay. The original backend position was restored and the crash buffer was empty. Full gate: 109 unit tests, 99/99 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 92/127 Verified (72%).

Scenario wave 13 completed on 2026-07-26 for `SUB-01`, with emulator evidence added but physical-phone acceptance still pending for `REL-07`. A cold login against real `5051` visibly entered `Loading subscriptions` with no Refresh, Unsubscribe, Mark all listened, or episode actions before resolving to the authoritative library; connected coverage independently pins the same non-mutating loading contract. Large-list regression now creates 80 rows, semantically scrolls to the final long title, and proves the selected action keeps episode ID `1080`. On Pixel 9, the 350-row unlistened Planet Money list was deeply scrolled to the long-titled episode ID `73`; its options remained reachable, Add to playlist produced `[16,18,26,73]`, the same row switched to Remove from playlist, and removal restored `[16,18,26]`. No application defect was found, no unrelated backend state changed, emulator network conditioning was restored to normal, and the crash buffer was empty. `REL-07` stays `Specified` until the agreed final physical-phone pass. Full gate: 109 unit tests, 100/100 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 93/127 Verified (73%).

Scenario wave 14 completed on 2026-07-26 for `APP-11`. Connected launch tests cover both a backend `503` and a refused logout connection. Two immediate Logout calls produce exactly one HTTP mutation, the application enters the unavailable state instead of inventing logout success, and an authoritative authenticated-session response restores the shell after the isolated test server returns. On Pixel 9 against real `5051`, connectivity was removed only from the emulator after authenticated Settings loaded. Logout showed `mpod is not reachable`, never showed Login, retained the persisted cookie store, and exposed Retry. Restoring connectivity and tapping Retry returned directly to the authoritative Subscriptions screen without credentials; no backend or library state was changed, emulator networking was restored, and the crash buffer was empty. No production-code defect was found. Full gate: 109 unit tests, 101/101 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 94/127 Verified (74%).

Scenario wave 15 completed on 2026-07-26 for `SUB-02`. A connected ViewModel regression starts with a structured initial `503`, proves that no library is invented, retries the exact load, and recovers the authoritative podcast/episode state; existing Compose coverage performs the visible `Try again` gesture. On Pixel 9, a host-only HTTP proxy passed authentication and unrelated traffic to real `5051` but returned `503 Controlled backend failure` only for the initial `GET /api/podcasts`. Subscriptions showed the exact error and a single `Try again` action without mutation controls. After the proxy returned to passthrough, the real tap loaded the authoritative one-podcast Planet Money library without restarting the app or changing backend state. The system proxy was cleared, direct backend connectivity restored, and the crash buffer was empty. No production-code defect was found; `SUB-14` remains separate because it requires an isolated two-podcast fixture with only one episode endpoint failing. Full gate: 109 unit tests, 102/102 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 95/127 Verified (75%).

Scenario wave 16 completed on 2026-07-26 for `APP-03`, `APP-04`, `SUB-03`, and `HOM-02`. The actual parent-project backend ran against a clean temporary SQLite database on isolated port `15051`; a host-only proxy routed only the test APK's expected `5051` address to it, leaving shared state untouched. Its real session response reported `setupRequired:true`, and Pixel 9 showed Setup without a Login substitute. One Create account gesture produced exactly one registration request, one user, one session, a persisted cookie, and authenticated Subscriptions. The isolated database remained at zero podcasts. Both Subscriptions and Home displayed the distinct no-podcast state, and their Add RSS feed and Import OPML controls opened the correct modal modes without submission. Connected coverage now immediately invokes Register twice and requires one HTTP request; existing Compose tests cover both empty-state gestures on each screen. The isolated backend and proxy were stopped, its app data cleared, direct `5051` connectivity restored, and the crash buffer was empty. Full gate: 109 unit tests, 102/102 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 99/127 Verified (78%).

Scenario wave 17 completed on 2026-07-26 for `SUB-04` and `SUB-14`. A fresh isolated backend imported two locally served RSS feeds. A host-only proxy returned a controlled `503` only for Alpha's episode endpoint while all other requests reached that backend. Pixel 9 kept the failure scoped to Alpha; Beta and its real episode remained reachable and usable by swiping. Restoring passthrough and tapping the visible Try again removed both error surfaces and restored Alpha without discarding Beta. A new connected ViewModel regression preserves that partial state and exact recovery. Both podcasts were then authoritatively marked listened. A force-stop/relaunch showed `All caught up` rather than the no-podcast state; Show all restored the listened Alpha episode and changed the header action to Show unlistened. Existing unit/Compose coverage protects the filtering contract and gesture. The temporary backend, RSS server, and proxy were stopped, test data cleared, direct `5051` connectivity restored, and the crash buffer was empty. Full gate: 109 unit tests, 103/103 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 101/127 Verified (80%).

Scenario wave 18 completed on 2026-07-26 for `SUB-12` and `REL-13`. An actual isolated backend with two controlled feeds accepted Refresh all, left the visible library usable while its async job ran, and entered its production retry path when one feed failed. Existing polling/Compose coverage plus a new connected terminal-job regression require `failed`/`lastError` to stop the spinner, show the backend error, retain the loaded podcast/episode, and dispatch one job. The audit found that the initial Home and Subscriptions load could be duplicated by ViewModel initialization plus first lifecycle resume; both ViewModels now synchronously reject a concurrent refresh and immediate-double-call tests pin one request chain. A host-only proxy delayed exactly one real `GET /api/podcasts` to test backend `5051` for 35 seconds. Cold launch plus background/foreground showed only `Loading subscriptions`, no mutation actions, and no duplicate request; the 30-second deadline ended in `Could not load subscriptions.` with `Try again`. Passthrough restoration plus that real gesture recovered the authoritative Planet Money library. QA proxy/app state were cleared, direct `5051` restored, and the crash buffer was empty. Full gate: 109 unit tests, 106/106 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 103/127 Verified (81%).

Scenario wave 19 physical-device acceptance promoted `PLY-01`, `PLY-02`, `PLY-04`, `PLY-09`, `PLY-17`, `PLY-18`, `SET-10`, `SET-11`, and `REL-07`. Xiaomi `23021RAA2Y` on Android 15 ran the current test APK against backend `5051`. System Dark was followed on clean install; explicit Light/Dark persisted across force-stop. Real audio Play/Pause, backend active state, position retention, and a 75% absolute seek to authoritative position `1299` passed. Episode 16 completed naturally, became listened, left the queue, and episode 18 auto-started. Notification and lock-screen metadata were correct, but the phone exposed a real defect: Media3 also published Previous/Next although the product decision requires Play/Pause only. PlaybackService now restricts the media-notification controller command set, connected coverage protects it, and the rebuilt phone APK showed only Pause in both surfaces. A process/service stop restored episode 18 at confirmed backend position, paused and without autoplay. The 360-row Planet Money list remained scrollable and opened the intended actions for a deep long-title row. Audio-focus, route-disconnect, controlled stream failure, backup/logout, and production smoke remain separate open checks. Full gate: 109 unit tests, 107/107 connected tests, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 112/127 Verified (88%).

Scenario wave 20 completed `PLY-14` on the physical Android 15 phone. A restricted temporary proxy listened only on this Mac's LAN address, rejected every target except test backend `192.168.0.222:5051`, and returned `503` only for episode audio. Episode 18 failed after four real source requests; Home exposed the approved recoverable message and Play control, MediaSession reported a source error at retained `9:18`, and no queue/active state was corrupted. Restoring passthrough and tapping the error-state Play control cleared the error and resumed the same episode at 1.3x without app restart. Backend remained active on episode 18 with queue `[18,26]`; the phone proxy was reset to `:0` and the temporary process stopped. No production-code change was required. The scenario map is now 113/127 Verified (89%).

Scenario wave 21 completed `APP-12` and `PLY-15` on the physical phone. Logout removed mpod's MediaSession and opened Login; a force-stop/cold launch remained logged out. Clearing the test package and launching again also opened Login with no cookie/session preferences restored, while connected coverage protects the explicit backup/device-transfer exclusions. The agreed `t/123` test session was restored afterward. For real competing audio, mpod played episode 18 before Chrome played a LAN-only generated 20-second WAV. Chrome acquired full `AUDIOFOCUS_GAIN`; its MediaSession became playing and mpod immediately paused at retained position with no error. Pausing Chrome and returning to mpod did not incorrectly auto-resume after permanent focus loss. The audio fixture was stopped without force-stopping the user's Chrome. No production-code change was required. The scenario map is now 115/127 Verified (91%).

Production release preflight was repeated from Android HEAD `8bdb68d`. The minified APK is `app/build/outputs/apk/release/app-release.apk`, package `com.prod.mpod`, version `1.0.11 (12)`, min SDK 34, target SDK 36, and 5,879,637 bytes. SHA-256 is `d07037fe533835f9cf3a9c7322424164230969d5010bc9ba28e56fcee259da57`. Static inspection found `192.168.0.222:5050` and no test `5051` endpoint. APK Signature Scheme v2 verification passed for the local-network acceptance artifact. The APK installed on the physical Android 15 phone and reached production Login, confirming production-server connectivity. `REL-10` remains Specified until the product owner completes Login and the authenticated production smoke path.

Scenario wave 22 completed `PLY-16` on the physical phone. With `HL S3` active, Bluetooth reported A2DP playback, STREAM_MUSIC selected `bt_a2dp`, and mpod played episode 18 at 1.3x. The product owner physically disconnected the headphones. Android removed the active Bluetooth device and returned STREAM_MUSIC routing to speaker, while mpod immediately became PAUSED at retained position `799174`. Home exposed Play without a player error, so audio did not unexpectedly continue through the speaker and playback remained recoverable. No production-code change was required. The scenario map is now 116/127 Verified (91%).

Scenario wave 23 completed `REL-10` on the physical Android 15 phone against production `5050`. The authenticated minified release loaded the eight-podcast library, restored Home and 1.3x playback, passed speed, Settings, MediaSession, background playback, and authoritative episode completion. The smoke pass found an R8-only playback-sync crash caused by anonymous generic Gson metadata being stripped, plus notification Previous/Next actions that the earlier controller-only restriction did not remove for multi-item queues. Pending playback persistence now uses a concrete array type, missing persistence cannot crash submission, and the notification provider itself filters to Play/Pause. The rebuilt minified APK survived repeated sync intervals, reported one notification action, and completed the six-minute episode into the correct three-item queue and paused next item. Full gate: 110/110 unit, 107/107 connected, debug/release lint, debug/test APKs, and minified release APK. The scenario map is now 117/127 Verified (92%); the nine deferred download rows remain pending redesign, and only `REL-12` remains for final artifact metadata and handoff.

Scenario wave 24 completed `REL-12`. The exact acceptance APK was rebuilt from committed Android revision `67ad83ff3c650b830bb8b1b3d58aadaf83e7bf82`, installed over production on the physical phone, and reopened the retained authenticated library. Artifact: package `com.prod.mpod`, version `1.0.11 (12)`, min SDK 34, target SDK 36, 5,879,637 bytes, SHA-256 `a693235de4645ae925d9be9e198ea75e4865c0b249bd0b521338b97d65b60e44`, endpoint `192.168.0.222:5050`, backend baseline `ac8a679f3dd38cbd800cb535f3b7eff5bc61b312`, APK Signature Scheme v2. The local-network release setup was accepted for the current scope, and all nine Download rows are explicitly Deferred pending the owner-planned redesign. The final map is 118/127 Verified and 9/127 Deferred, with no Specified, Open, or Failed rows in the current release scope.

Post-acceptance maintenance on 2026-07-27 fixed defects found during product-owner review. Commit `7810855` routes podcast covers through the authenticated backend image endpoint and shared cookie-aware image loader, displays scheduler timestamps in the device time zone, and restores the approved Settings footer to only `Current app build`. Commit `a72145b` prevents unchanged Home/Subscriptions reconciliation from rebuilding and preparing the ExoPlayer queue, moves large subscription loads off the UI dispatcher, removes unnecessary primary-navigation transitions, memoizes episode filtering, and preserves loaded Home content during background reloads. The full gate passed at 117/117 unit tests, 107/107 connected tests, debug/release lint, and debug/release assembly. On Pixel 9 emulator, MediaSession remained continuously `PLAYING` with advancing position across repeated Home/Subscriptions/Settings navigation; the product owner subsequently reviewed the corrected application and reported the changes acceptable. These commits update the current source/test baseline but do not change the immutable checksum or revision recorded for the wave-24 production acceptance APK.

Build maintenance on 2026-07-28 consolidated GitHub automation into one Release workflow. GitHub and local release builds now use JetBrains Runtime 21 and the checked-in `1.0.12 (13)` version instead of deriving product versions from `github.run_number`. The workflow preserves unit tests, Android-test APK compilation, Debug/Release lint, report upload, and minified Release assembly; the separate Android quality/emulator workflow was removed by product-owner decision. Production no longer constructs the OkHttp BASIC logging interceptor, while Debug retains it; focused unit tests protect both outcomes. The exact workflow commands passed locally under Android Studio JBR 21: 119/119 unit tests, Android-test APK compilation, Debug/Release lint, and minified Release assembly. Static inspection of the resulting `com.prod.mpod` APK confirmed `1.0.12 (13)`, no debuggable manifest flag, and no `HttpLoggingInterceptor` symbol after R8.

Playback contract maintenance on 2026-07-28 follows backend commit `6c0ce47`. Test backend `5051` was still running `e831ed9`; a direct 20/30-second `completed:false` probe reproduced the obsolete automatic completion, so only the test container was rebuilt to `6c0ce47` and production `5050` was not touched. The repeated direct probe and Pixel 9 E2E retained near-end progress without listened/playlist side effects. Last-item completion selected the backend fallback from zero when no state existed. A saved-position case exposed that Android forced preferred completion targets to zero; target resolution now restores backend playback state, and the repeated fixture opened at exactly `2:00`. The same pass fixed Play/Pause during buffering by using `playWhenReady` as the playback intent, and removed all remaining client-side 15-second reconciliation logic. Full gate: 121/121 unit tests, 107/107 connected tests, Debug/Release lint, and minified Release assembly.

Subscriptions continuity maintenance on 2026-07-29 implements an in-memory, authenticated-session-scoped stale-while-revalidate policy. A cold load renders `Loading subscriptions` and cannot briefly claim `No podcasts`; after the first authoritative response, revisiting or recreating the screen renders the cached podcast/episode content immediately while reconciliation runs silently. A background refresh failure keeps that content usable and exposes the scoped error, while logout, successful login/register, and global session expiry clear the cache so data cannot cross sessions. Two focused ViewModel regressions cover recreation and refresh failure, the session-expiry regression covers cache clearing, and a real Pixel 9 emulator pass with a two-second network delay verified both the cold loading frame and cached Settings → Subscriptions return without an empty-library frame. The full 122/122 unit and 109/109 connected gates, Debug/Release lint, and minified Release assembly passed.

One backend follow-up remains recorded in the scenario map: a successful podcast deletion left an orphan episode row in `/api/playlist`, invisible in `/api/playback/queue`, and that row blocked the next reorder until explicit deletion. The former completion-threshold follow-up `BE-FU-02` is resolved by `6c0ce47`.

For each scenario wave: match reusable evidence, execute the missing real path, record the result, fix failures in scenario-scoped commits, and rerun the scenario plus affected dependencies.

Exit criterion: every visible core action has repeatable evidence of the expected final state; the complete regression gate passes; no open P0/P1 functional defect remains.

### Stage 5 — Mobile reliability gate

Goal: ensure the functionally complete application keeps working under normal Android lifecycle and connectivity changes.

Required scope:

- Rotation and process recreation during auth, playlist mutations, downloads, Settings saves, and playback.
- Background/foreground during unsubscribe Undo, document-provider flows, downloads, and playback.
- Offline, slow response, timeout, retry, backend restart, and expired session.
- Audio focus, noisy route, Bluetooth/headset changes, audio-network loss, service/process termination, completion, and auto-next.
- Long podcast, episode, and queue lists only to the point required to exclude broken actions, crashes, or unusable stalls.

Exit criterion: core state is not corrupted or falsely reported, interrupted actions recover predictably, and no P0/P1 reliability defect remains.

### Stage 6 — Release APK acceptance

Goal: produce one release APK from the verified MVP and perform the project-approved production smoke test.

Required scope:

- Complete every release-scope PRD scenario and the full regression gate successfully; record every explicitly deferred redesign without presenting it as verified.
- Switch the release configuration to production server `5050` and assemble the release APK.
- On production, smoke-test login, subscriptions, playback, playback speed, episode completion, Settings, MediaSession, and background playback.
- Record APK checksum, version, commit, production backend, checks performed, and every known limitation.

Exit criterion: no critical defect is found in the production smoke path; the APK is ready for release.

</details>

## Current standalone delivery stages

### Stage 7 — Standalone App Conversion (`mpoddy`)

Goal: Convert the application from a client for the mpod backend Go server into a standalone, local-first Android podcast player (`mpoddy`).

Completed work (commit `8a25520` and `5f72581`):

- **Local Room Database**: Replaced REST client (`MpodApi`) and remote synchronization with Room database (`MpodDatabase`, `PodcastDao`, `EpisodeDao`, `PlaylistDao`). Room entities: `PodcastEntity`, `EpisodeEntity`, `PlaylistItemEntity`.
- **Feed & OPML Engines**: Implemented local `RssFeedParser` (XML-based podcast feed parser with enclosure extraction, artwork resolution, and date parsing) and `OpmlParser` (import/export OPML directly).
- **Network Proxy & Feeds**: Implemented `ProxyHttpClientFactory` supporting direct, HTTP, and SOCKS5 proxies for podcast feed fetching and media streaming. Enabled cleartext traffic for HTTP podcast feeds (e.g. Radio-T).
- **Smart Listening**: Implemented `SmartListeningManager` for fully automatic background downloading of eligible playlist episodes and automatic cleanup upon completion or marking listened. Product-owner decision: the feature has no user-facing settings.
- **DataStore Migration**: Implemented `AppSettingsDataStore` for app theme mode (System/Light/Dark), playback speed, Auto refresh, and Proxy settings.
- **UI & Navigation Modernization**: Removed all authentication screens (Login, Setup, BackendUnavailable). Main navigation streamlined to Player, Subscriptions, Settings, and Add podcast modal. Renamed application branding to `mpoddy` with updated Figma icon.

### Stage 8 — Post-Migration Hardening & Bugfixes

Goal: Fix regressions, enhance feed parsing robustness, ensure atomic DB operations, and update UI touch targets.

Completed work (commits `f54cd4e` through `31521d6`):

- **Atomic Playlist Reordering**: Made playlist reordering atomic using Room `@Transaction` to prevent broken queue states during concurrent operations (`4130c7e`).
- **Date Parsing Robustness**: Made RSS date parsing thread-safe (`2825efd`), fallback unparseable dates to epoch 0 instead of current timestamp (`4e8bc56`, `f54cd4e`).
- **OkHttp Client Caching**: Cached OkHttp instances across repository calls to prevent socket/connection leaks (`f54cd4e`).
- **Subscription Deduplication**: Normalized feed URLs before subscription duplicate checks (`dd7aa5a`).
- **Smart Listening Lifecycle**: Consolidated `SmartListeningManager` observation to a single lifecycle trigger (`955f755`).
- **Dynamic App Version**: Derived displayed app version from `BuildConfig.VERSION_NAME` (`881e71e`).
- **DataStore Theme Integration**: Migrated theme observation completely to DataStore Flow with system default fallback (`ac5a9fd`, `0de5260`).
- **Unsubscribe Cleanup**: Cleared `activeEpisodeId` and invalidates playback queue when unsubscribing a podcast (`3db4d2c`).
- **Touch Target Accessibility**: Enforced 48dp minimum touch target for `MpodSwitch` (`345f347`).
- **Audio File Extension**: Derived downloaded audio file extensions directly from feed enclosure URLs (`b1624c4`).
- **Unit Tests**: Added JVM unit test suite covering `RssFeedParser`, `OpmlParser`, XML parsing with kxml2, `ProxyHttpClientFactory`, and local model reconciliation (`bdf4d06`, `2a936b0`).

## Priorities

| Priority | Definition |
|---|---|
| P0 | Local data loss/corruption, unsafe file or network behavior, unusable startup, or playback/app-wide crash with no workaround |
| P1 | Core MVP flow is broken or gives an incorrect authoritative state |
| P2 | Important defect with a reasonable workaround, major visual mismatch, or missing non-critical coverage |
| P3 | Polish, minor inconsistency, low-risk technical debt, or deferred enhancement |

## Product-owner input

There are no known unanswered product questions blocking the standalone functional audit. Current decisions for OPML results, inline episode actions, playback completion, automatic Smart Listening, proxy configuration, and local cleanup are recorded in `docs/android-user-scenarios.md`.

## Stage report template

Every completed stage report must include:

- Scope completed.
- APK version, when installed.
- Commit and pushed branch.
- Automated checks and their counts.
- Emulator/real-feed/local-storage/physical-device checks actually performed.
- Known limitations or deferred findings.
- Exact acceptance request for the product owner.
