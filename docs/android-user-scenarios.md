# paab Android — functional user scenarios

Last updated: 2026-08-31 (Smart Listening confirmed as fully automatic with no user settings)

## Purpose

This is the working map for making the Android application functionally complete. Work is planned, implemented, tested, and accepted by complete user scenarios rather than by screens, callbacks, or test counts.

The scenario map covers the MVP needed for a reliable working standalone application (`paab`). Pixel-perfect visual parity, extended accessibility, and performance polish remain outside this map unless they make a core action unreachable, unreadable, misleading, or unusable.

## Source priority

Expected behavior is taken from these sources, in order:

1. Explicit product-owner decisions in the Android project chat.
2. This scenario map and `docs/android-delivery-plan.md` after confirmed decisions are recorded.
3. Android screens and mobile components in the paab Figma file.
4. Standalone application requirements, local Room database contracts, RSS/OPML standards, and Jetpack Media3 lifecycle.

When a required behavior is absent or the sources disagree, the scenario is marked `Open`. It must not be implemented from an assumption.

Explicit chat decisions override stale Figma states. In particular, the first bottom navigation destination is labeled `Player` in bottom navigation and has no header actions; a floating mini-player is available across all other screens (Subscriptions, Audiobooks, Settings, and nested screens) above the bottom navigation bar when enabled via the "Use mini player" setting (enabled by default). Tapping the mini-player pill background performs no action; controls provide -15s rewind, Play/Pause toggle, and +30s forward. Subscription episodes have no Play action outside the playlist, Mark all listened has no confirmation dialog, and the start destination is Subscriptions. Episode actions are shown inline on the Player playlist and Subscriptions episode cards rather than through an episode action bottom sheet. Bottom sheets remain for playback-speed selection; Add podcast remains a modal overlay/card flow.

Notification and alert banners are rendered at the top of the screen (with status-bar padding and 10dp top offset) so that they never obstruct bottom navigation or gesture insets. A strict "Single Active Banner" policy (Variant B — Last-in wins) is enforced: triggering a new pending action immediately commits any prior pending action to the Room DB and resets the 15-second undo countdown for the latest action. Dismissing via `[✕]` immediately commits the action. Banners use a unified dark-surface card layout (`RoundedCornerShape(16.dp)`, `FigmaShadowStyle.Sm`), high-contrast white text (`onSurface`), filled primary green action buttons (`height = 36.dp, radius = 8.dp`), and green dismiss icons. Error banners specifically apply a `1.5.dp` solid border in `MaterialTheme.colorScheme.error` (`#F83D41`), while undo banners have no border.

## Scenario status

| Status | Meaning |
|---|---|
| Specified | Expected outcome is known, but the complete evidence has not been audited against this map |
| Deferred | The product owner explicitly removed the scenario from the current release scope pending a redesign |
| Open | A product decision is required before implementation or acceptance |
| Failed | The complete scenario was executed and did not reach the expected result |
| Verified | The complete required evidence passed against the local database and real feeds/devices |
| Accepted | The product owner accepted the scenario in the handed-off APK |
| Retired | Scenario superseded by the transition to standalone local architecture (e.g. backend auth) |

## Evidence levels

| Code | Evidence |
|---|---|
| C | Contract, parser, or state/business unit test |
| U | Compose test using the real user gesture and checking the visible result |
| E | End-to-end on the Pixel 9 emulator with local Room database and real RSS feeds |
| L | Android lifecycle/connectivity interruption check |
| D | Physical Android 14+ phone check |
| R | Minified release-variant smoke check (`com.paab.app`) |

## P0 — application entry, local persistence, and startup

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| APP-01 | Cold launch with existing subscriptions | Room DB loads stored podcasts/episodes into memory on IO dispatcher; UI renders Subscriptions without an authentication step | C,U,E | Verified |
| APP-02 | Cold launch with empty database | App starts directly on Subscriptions showing the empty library state with Add RSS and Import OPML actions | C,U,E | Verified |
| APP-03 | Process recreation / rotation on startup | Database state and selected tab are restored without duplicated initialization or database locks | U,L | Verified |
| APP-04 | Relaunch after cleared app data | App starts cleanly with empty Room DB and default DataStore preferences (System theme and Direct proxy); automatic Smart Listening requires no preference initialization | C,E,L,R | Verified |
| APP-05–APP-11 | Remote backend auth/login/logout/session | Retired with migration to standalone offline-capable player architecture (commit `8a25520`) | — | Retired |

## P1 — navigation and application shell

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| NAV-01 | Launch application | Subscriptions is the default initial selected destination | U,E | Verified |
| NAV-02 | Switch among Player, Subscriptions, and Settings | Each destination opens once and selected-tab state is truthful; Player opens the Player/Now playing route | U,E | Verified |
| NAV-03 | Tap Add podcast from bottom navigation | Add modal opens above the current destination; closing it returns without an unintended mutation | U,E | Verified |
| NAV-04 | Press Android Back from a modal or secondary state | The top modal/state closes before leaving the application | U,E | Verified |
| NAV-05 | Background and restore the app on a primary destination | The user does not land on a wrong destination or duplicate screen | U,L | Verified |
| NAV-06 | Floating mini-player across non-Player screens | When "Use mini player" setting is enabled, a compact floating pill player appears above the bottom navigation bar on all screens except Player (Home). Provides -15s rewind, Play/Pause toggle, and +30s forward. Tapping the pill background executes no action; displayed even when playback is idle/paused | C,U | Specified |

## P1 — adding podcasts and OPML import

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| ADD-01 | Open Add podcast and switch RSS/OPML modes | Correct fields and actions are shown; no submission occurs while switching | U | Verified |
| ADD-02 | Submit a blank or non-HTTP(S) RSS address | Invalid input is rejected locally and no request is sent | C,U | Verified |
| ADD-03 | Add a valid reachable RSS feed | Direct RSS parser fetches feed, inserts podcast and episodes into Room DB, modal closes, Subscriptions updates | C,U,E | Verified |
| ADD-04 | Add an already subscribed feed (including normalized URL variations) | Normalized URL match detects duplicate, duplicate error is shown, no duplicate Room entity created | C,U,E | Verified |
| ADD-05 | Add an unreachable or invalid feed | Feed parser error is shown, modal stays usable, and Room DB remains unchanged | C,U,E | Verified |
| ADD-06 | Submit RSS during a slow network request | Duplicate submission is blocked and loading state remains truthful until completion | U,E,L | Verified |
| ADD-07 | Open Android document picker and cancel | No import occurs and the Add modal remains usable without a false error | U,E | Verified |
| ADD-08 | Select a readable valid OPML file | Local XML parser reads file, inserts new feeds into Room DB, imported subscriptions appear after success | C,U,E | Verified |
| ADD-09 | Import OPML containing duplicates or skipped entries | Modal replaces the form with `Import completed`, exact imported/skipped counts, and `Done`; no duplicate subscriptions created | C,U,E | Verified |
| ADD-10 | Select an OPML file larger than 5,000,000 bytes | Stream limit rejects oversized file with approved error before parsing; no partial import | C,U,E | Verified |
| ADD-11 | Selected document cannot be reopened/read or parse fails | Specific error is surfaced and choosing/importing again is possible | C,U,E,L | Verified |
| ADD-12 | Background/restore during document selection or import | No crash, duplicate import, or false success occurs | U,L | Verified |

## P1 — subscriptions, feed refresh, and Smart Listening

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| SUB-01 | Open Subscriptions while data loads from Room | Room Flow loads quickly; neutral loading state prevents mutating unready state | U,E | Verified |
| SUB-02 | Subscriptions load / DB query error | Error banner visible and Try again retries loading from Room DB | U,E | Verified |
| SUB-03 | No podcasts are subscribed | Empty state offers Add RSS feed and Import OPML; both open the correct modal mode | U,E | Verified |
| SUB-04 | All subscribed episodes are listened in Unlistened mode | Caught-up state is distinct from an empty library and can switch to Show all | C,U,E | Verified |
| SUB-05 | Swipe between podcast cards | Selected podcast, counts, artwork, episode list, and podcast-scoped actions change together and always target the same podcast ID; header summarizes counts (e.g. `12 podcasts · 2 unlistened`) | U,E | Verified — `dda7734` + `da4c6a7`; product acceptance passed on Pixel 9 API 37 at `43b36ea` |
| SUB-06 | Toggle Show all / Show unlistened | Icon and visible podcasts/episodes match the selected filter | C,U,E | Verified |
| SUB-07 | Podcast artwork loads successfully | Real artwork is loaded and cached via Coil/OkHttp | U,E | Verified |
| SUB-08 | Artwork is missing, invalid, or fails to load | Approved Figma fallback artwork drawable is rendered | U,E | Verified |
| SUB-09 | Refresh one podcast successfully | RSS feed is fetched directly; updated episodes and metadata persist to Room DB | C,U,E | Verified |
| SUB-10 | Refresh one podcast fails | Feed error is displayed on that podcast card; Retry repeats the refresh | C,U,E | Verified |
| SUB-11 | Refresh all podcasts successfully | Feeds are fetched in parallel; updated episodes persist to Room DB; progress indicator reflects completion | C,U,E | Verified |
| SUB-12 | One feed fails during Refresh all | Other feeds finish successfully; partial failure is surfaced without breaking the library or recording a normal successful `Last refresh` result | C,U,E | Verified — `341002d`; partial/all-failed/full-success product acceptance passed on Pixel 9 API 37 at `43b36ea` |
| SUB-13 | Network drops during feed refresh | Network failure is caught gracefully; previous Room DB state remains intact | C,E,L | Verified |
| SUB-14 | Episode list for one podcast fails parsing while others load | Failure stays scoped to that podcast; other podcasts remain usable | U,E | Verified |
| SUB-15 | Tap Unsubscribe, then Undo within 15 seconds | Unsubscribe job is cancelled and podcast remains in Room DB and UI | C,U,E,L | Verified |
| SUB-15b | Unsubscribe from another podcast while an undo countdown is active (Variant B) | Prior pending unsubscribe is committed immediately to Room DB; countdown resets to 15s for the newly unsubscribed podcast | C,U | Verified |
| SUB-15c | Tap dismiss ([✕]) on Unsubscribe Undo banner | Pending unsubscribe is committed immediately to Room DB and banner is dismissed without waiting for the timer | C,U | Verified |
| SUB-16 | Let the 15-second unsubscribe countdown expire | Podcast and its episodes are deleted from Room DB; active episode cleared if belonging to this podcast | C,U,E,L | Verified |
| SUB-17 | Database error during delete | Error is surfaced and podcast remains visible in Room DB | C,U,E,L | Verified |
| SUB-18 | Re-enter or recreate Subscriptions after a successful load | Room Flow delivers cached state immediately without empty-library flicker | C,U,E,L | Verified |

## P1 — episode actions and local playlist state

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| EPS-01 | Use an episode action in Subscriptions | Allowed actions are shown inline on the episode card (Add/Remove from playlist, Mark listened/unlistened, Show notes) | U | Verified |
| EPS-02 | Add an episode to playlist | Room DB `playlist_items` table is updated; row/count/menu update to In playlist / Remove | C,U,E | Verified |
| EPS-03 | Add to playlist fails | Optimistic UI rolls back target episode and error is surfaced | C,U,E | Verified |
| EPS-04 | Remove a non-active episode from playlist | Room DB removes item, marks episode listened (`is_listened = true`), cleans up downloaded audio file; unrelated playback is uninterrupted | C,U,E | Verified |
| EPS-05 | Remove the active episode from playlist | Room DB removes item, marks episode listened (`is_listened = true`), cleans up audio file; Room active state and Player reconcile without stale playback or unintended autoplay | C,U,E | Verified |
| EPS-06 | Mark an episode listened | Room DB marks it listened, removes it from playlist, triggers Smart Listening audio file cleanup, UI reconciles | C,U,E | Verified |
| EPS-07 | Mark a listened episode unlistened | Room DB changes episode to unlistened; not silently re-added to playlist; deleted media is not restored | C,U,E | Verified |
| EPS-08 | Mark listened/unlistened database error | Target state rolls back and Room DB state remains consistent | C,U,E | Verified |
| EPS-09 | Mark all listened for selected podcast | One consistent episode set is marked listened, removed from the playlist/queue, and scheduled for observable local-file cleanup without stale downloaded state during a concurrent feed refresh | C,U,E | Verified — 23.09.2026: concurrent refresh/download cleanup and repeated command checked through release UI and direct Room/files inspection; 19 JVM consistency tests and 8 Android transaction tests PASS. See the archived storage-evidence and technical-gate reports (removed during the paab rename) |
| EPS-10 | Repeat Mark all listened | Repeat succeeds idempotently with zero mutations | C,U,E | Verified |
| EPS-11 | Open Show notes with episode description | Notes render sanitized HTML/text in a scrollable modal | C,U,E | Verified |
| EPS-12 | Open Show notes when notes are absent | Truthful empty-notes state opens instead of a broken or blank modal | C,U,E | Verified |
| EPS-13 | Tap a link in Show notes | The URL opens through the Android system browser | U,E | Verified |

## P1 — Player, queue, and playback interaction

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| HOM-01 | Open Player while queue loads | Loading is visible; Room Flow delivers queue items reactively | U,E | Verified |
| HOM-02 | Open Player with no subscriptions | No-podcast state offers Add RSS and Import OPML | U,E | Verified |
| HOM-03 | Open Player with subscriptions but an empty playlist | Empty-playlist state is distinct from no subscriptions and navigation remains usable | U,E | Verified |
| HOM-04 | Open Player with a queue and no active episode | First queue item is displayed without autoplay | C,U,E | Verified |
| HOM-05 | Open Player with saved active playback | Correct episode and saved position restore from Room DB without autoplay | C,U,E,L | Verified |
| HOM-06 | Tap a queue row | That episode becomes active and starts playing via Media3 | C,U,E | Verified |
| HOM-07 | Use a Player queue item action | Play/Pause and Remove from playlist are available inline on the queue item | U | Verified |
| HOM-08 | Long-press and drag a queue row | Visible order and Room DB `playlist_items` order change together atomically via `@Transaction` | C,U,E | Verified |
| HOM-09 | Queue reorder fails | UI returns to previous DB order and shows a truthful error | C,U,E | Verified |
| HOM-10 | Local DB updates from background Smart Listening or feed refresh | Player reconciles reactively via Room Flow without duplicate/stale rows | C,E,L | Verified |
| HOM-11 | Use Player after its queue becomes empty | Player and active state clear; no stale playable card remains | C,U,E | Verified |

## P0/P1 — media playback and lifecycle

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| PLY-01 | Tap Play on the displayed episode | Real audio starts via Media3 ExoPlayer, button changes to Pause, active episode persisted | C,U,E,D | Verified |
| PLY-02 | Tap Pause | Audio stops, position is retained and synced to Room DB, Resume continues same episode | C,U,E,D | Verified |
| PLY-03 | Tap rewind 10 or forward 15 | Player seeks by the requested amount within valid bounds and updates playback position | C,U,E | Verified |
| PLY-04 | Tap or drag the progress track | Playback moves to the absolute selected position and stores accepted position | C,U,E,D | Verified |
| PLY-05 | Seek backward / forward near boundary | UI previews drag and dispatches single final seek position upon release | C,E | Verified |
| PLY-06 | Change playback speed | Each supported value 0.5/0.75/1/1.3/1.5/2 takes effect in ExoPlayer and persists to DataStore | C,U,E | Verified |
| PLY-07 | Relaunch with a saved playback speed | Confirmed speed is restored before playback starts | C,E,L | Verified |
| PLY-08 | Play continuously | Left label shows elapsed time, right label shows remaining time as `max(duration - position, 0)` | C,U,E | Verified |
| PLY-09 | Finish an episode naturally | Media3 natural completion marks episode listened in Room, removes from playlist, triggers Smart Listening cleanup, and auto-starts next eligible item | C,E,D | Verified |
| PLY-10 | Pause or seek inside the final 15 seconds | Position is stored as progress; episode is not prematurely marked listened | C,E | Verified |
| PLY-11 | Finish the last playlist item | Completed item is marked listened; playback stops cleanly and queue becomes empty | C,E | Verified |
| PLY-12 | Playback state persistence | Active episode and position persist to Room DB on pause/stop and survive process recreation | C,E,L | Verified |
| PLY-13 | Guard against duplicate completion | Guard prevents race conditions when natural completion and UI mark-listened coincide | C,E,L | Verified |
| PLY-14 | Audio stream fails before or during playback | Player shows a recoverable error banner; user can retry | U,E,L,D | Verified |
| PLY-15 | Another app requests audio focus | Playback pauses/ducks according to Android audio focus rules | E,L,D | Verified |
| PLY-16 | Headphones/Bluetooth route disconnects | Playback pauses immediately on noisy route event without continuing through speaker | E,L,D | Verified |
| PLY-17 | Background, lock screen, notification controls | Media notification and lock screen show episode metadata and Play/Pause control only | E,L,D | Verified |
| PLY-18 | Service/app process is stopped during playback | On next launch, local state restores predictably without autoplay | C,E,L,D | Verified |
| PLY-19 | Media playback via proxy | Audio streams correctly when HTTP or SOCKS5 proxy is configured in Settings | C,E,L | Verified |

## P1 — Smart Listening and local file lifecycle

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| DLD-01 | Smart Listening observes an eligible episode added to the playlist | The background subsystem automatically schedules its download without user configuration | C,U,E | Verified |
| DLD-02 | Open Settings before or during automatic downloading | Settings exposes no Smart Listening toggle, episode limit, Wi-Fi-only option, or other user control; downloading remains automatic | U,E | Specified |
| DLD-03 | Smart Listening download failure | Transient failure is caught without corrupting database or blocking other downloads | C,U,E | Verified |
| DLD-04 | Play an episode with local download | Playback uses downloaded local audio file directly | E,D | Verified |
| DLD-05 | Mark a downloaded episode listened | Downloaded audio file is deleted automatically according to the internal lifecycle policy | C,E | Verified |
| DLD-06 | Unsubscribe podcast with downloaded episodes | Downloaded audio files for that podcast are cleaned up from storage | C,E | Verified |
| DLD-07 | Audio file extension derivation | Downloaded file extension is derived from feed enclosure URL (e.g. .mp3, .m4a) | C,E | Verified |

## P1 — Settings, DataStore preferences, and OPML export

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| SET-01 | Open Settings | Theme, Auto refresh, Proxy configuration, OPML Export, and Build Info are rendered; Smart Listening controls are absent | U,E | Specified |
| SET-02 | First install follows system theme | App respects Android system night mode by default | C,U,E,D | Verified |
| SET-03 | Toggle Theme (System / Light / Dark) | Theme updates immediately across all screens and persists to DataStore | C,U,E,D | Verified |
| SET-04 | Look for Smart Listening configuration | No enable/disable, per-podcast limit, Wi-Fi-only, or cleanup setting exists because the feature is fully automatic | C,U,E | Specified |
| SET-05 | SOCKS5 proxy card & master switch | Grouped card with "Use SOCKS5 proxy" switch; when off, configuration is collapsed; when on without servers, displays setup warning prompt and "Add new proxy" button; when on with servers, displays active server and "Add new proxy" button; when active server is checking, displays "Connecting..."; on connection failure, displays error status in destructive red ("<Name> cant connect to proxy" or "No internet connection") while transparently allowing direct connection fallback with warning | C,U,E | Specified |
| SET-06 | Choose proxy server bottom sheet | Opens bottom sheet with saved proxy profiles; active server is highlighted by accent text color (no radio buttons); each item has an edit icon; selecting a server sets it as active, closes the sheet, and initiates connection health check | C,U,E | Specified |
| SET-06a | Add proxy server screen | Standalone screen with back button, Server name, Proxy address:port, optional Username, optional Password (masked with toggle), and "Save" button; validates non-empty name, valid port, and paired credentials (username requires password and vice versa); saving immediately returns to Settings while executing background connectivity check | C,U,E | Specified |
| SET-06b | Edit & delete proxy server screen | Standalone screen with back button, pre-filled inputs, "Save changes" button, and "Delete server" action; validates paired credentials; saving returns immediately while background check runs; deleting removes profile and clears active selection | C,U,E | Specified |
| SET-06c | Proxy validation, health check & network routing | Local validation enforces non-empty name, valid host:port (1–65535), and paired credentials (username requires password and vice versa); background probe tests SOCKS5 connectivity without direct fallback; if proxy fails, a top notification banner with "Edit" action appears, and the active proxy subtitle displays red error text; runtime socket failures update the active error state; OkHttp routes traffic via SOCKS5 proxy when active, with graceful direct fallback | C,U,E | Specified |
| SET-07 | Export OPML to file | Opens Android document picker and writes valid OPML XML with all subscriptions | C,U,E | Verified |
| SET-08 | Cancel OPML export picker | Cancellation is a no-op without false error | U,E | Verified |
| SET-09 | Export file write failure | Specific recoverable error is displayed | C,U,E,L | Verified |
| SET-10 | View application version | Settings displays `Current app build: <versionName>` derived from `BuildConfig.VERSION_NAME` | U,E,R | Verified |
| SET-11 | Toggle 48dp PaabSwitch | Switch toggle meets 48dp accessibility touch target | C,U | Verified |
| SET-12 | Toggle "Use mini player" setting | Grouped card with "Use mini player" switch ("Control playback from any screen with compact player.") placed between "Use dark theme" and "Export OPML" cards (Figma `1264:6524`). Enabled by default; toggling persists to DataStore and controls mini-player visibility across non-player screens | C,U | Specified |

## P1 — audiobooks and local media library

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| ABK-01 | Select audiobooks directory via system picker | App launches system document tree picker (`OpenDocumentTree`), user grants directory, app takes persistable URI permission and saves tree URI; empty state transitions to library view | U,C | Verified |
| ABK-02 | Scan multi-file audiobook folder | Fast non-blocking scan using low-level `ContentResolver.query` on `Dispatchers.IO` identifies book folder, parent as author, filters supported extensions (`.mp3`, `.m4b`, `.m4a`), and sorts tracks via natural sort (`1, 2, ... 10`) into `audiobook_tracks` | U | Verified |
| ABK-03 | Extract cover art | Scanner checks directory for `cover.jpg` / `folder.jpg` / `.png`; falls back to embedded ID3v2 APIC or MP4 `covr` via `MediaMetadataRetriever`, and finally to approved fallback audio art | U | Verified |
| ABK-04 | Standalone single-file audiobook | Single audio file (`.m4b`/`.mp3`) selected via picker is registered as standalone book entity without subfolder requirements | U | Verified |
| ABK-05 | Manual Rescan library | Rescan button re-queries directory structure without touching active queue or `audiobook_playlist_tracks`; marks removed files as missing; adds new files to catalog without inserting them into existing queue | U | Verified |
| ABK-05b | Missing or removed audiobook file during playback | If a track file becomes inaccessible (`FileNotFoundException`), playback does not crash; surfaces `PaabStatusBanner` ("File not found: <filename>"), marks track unavailable in UI, and auto-skips to next selected track during continuous playback | U | Verified |
| ABK-06 | Add book to queue ("1 book = 1 queue item") | Adding an audiobook creates exactly one row in `playlist_items` displaying `Chapter X / Y` and `mm:ss / mm:ss` on separate lines (omitting the chapter line for single-file/single-chapter audiobooks); duplicate additions merge selected chapters seamlessly | U | Verified |
| ABK-07 | Select chapters in file manager modal | Tapping book folder in Abooks library opens modal with chapter names, lengths, and playlist add/remove toggles (`hugeicons/play-list-add`/`remove`) without Play/Pause controls | U | Verified |
| ABK-08 | Open Show chapters modal in Player | Tapping Show chapters on playing book opens `Chapters Mobile` modal displaying playing chapter with timer and Pause/Play, unlistened with Play, and listened with Replay | U | Verified |
| ABK-09 | Continuous playback and gapless transition | Media3 ExoPlayer dynamic 2-track sliding window (`[Current, Next]`) buffers next selected track; transitions automatically without silence or click upon `STATE_ENDED` | C,E | Specified (awaiting emulator re-run on current revision; physical phone not tested) |
| ABK-09b | Cold/idle audiobook playback and mixed-queue persistence | Active queue selection is persisted via polymorphic `activeQueueItemId` (`episode:<id>` / `audiobook:<id>`) across cold service restarts in mixed `[podcast, audiobook]` queues; when stored selection is stale or absent and ExoPlayer is idle/empty, `PlaybackService` resolves the queued item cleanly, and tapping Play on `HomeScreen` / `MiniPlayer` (or after `playerError -> prepare()`) recovers and starts playback reliably | C,U,E | Specified (covered by `AudiobookPlaybackE2ETest`, `PlaybackQueueReconciliationTest`, `HomeScreenTest`; awaiting emulator re-run on current revision) |
| ABK-10 | Complete audiobook and queue removal | When final selected chapter completes, book is removed from `playlist_items`, all chapter playback positions and `is_listened` flags are atomically reset to 0 in Room, and player advances to next queue item | U | Verified |
| ABK-11 | Strictly Read-Only asset protection | Audiobooks and chapter files on disk are permanent library assets; `SmartListeningManager` lifecycle never deletes or alters audiobook files upon completion or queue removal | U | Verified |
| ABK-12 | Unified seek step (-15s / +30s) | Rewind 15s and Fast-forward 30s are applied uniformly across the entire app for both podcasts and audiobooks | U | Verified |
| ABK-13 | Separate playback speed settings | Audiobooks default to 1.0x and podcasts to 1.3x; speed changes for audiobooks persist in DataStore (`audiobookPlaybackSpeed`) without altering podcast speed | U | Verified |
| ABK-14 | Go to time numeric input | Tapping elapsed time label in Player opens `PlayerMobileTimeInput` custom numpad dialog; typing shifts digits into HH:MM:SS; tapping Done seeks ExoPlayer directly to target position | U | Verified |

## P0/P1 — cross-cutting reliability and delivery

| ID | User scenario | Expected result | Evidence | Status |
|---|---|---|---|---|
| REL-01 | Rotate during modal or input entry | Entered RSS URL, OPML picker state, and modal visibility survive configuration change | U,L | Verified |
| REL-02 | Room database concurrency & transaction integrity | Multi-table mutations (reordering, unsubscribe, mark all listened) use `@Transaction` | C,E,L | Verified |
| REL-03 | Feed XML parsing resilience | Corrupted/malformed dates, HTML entities, and encoding variations parse safely without crash | C,U,E | Verified |
| REL-04 | Network offline / timeout during feed refresh | Graceful network error handling without wiping existing Room DB data | C,E,L | Verified |
| REL-05 | Process recreation with background playback | Foreground `PlaybackService` maintains MediaSession and audio continuity | C,E,L,D | Verified |
| REL-06 | Scrolling large subscription and episode lists | Smooth scrolling with LazyColumn and memoized state | U,E,D | Verified |
| REL-07 | Build release APK (`com.paab.app`) | Minified release APK with ProGuard rules for Room, Hilt, Media3, and Coroutines | C,R,D | Verified |

## Resolved scenario decisions

The following decisions define the standalone `paab` product:

1. The app has no backend account, setup, session, or logout flow. It opens directly into the local Subscriptions library.
2. Room is authoritative for podcasts, episodes, playlist order, active episode, listened state, and saved position. Multi-table mutations that must stay consistent use Room transactions.
3. Android fetches and parses RSS 2.0/Atom directly. A refresh failure never erases the previously stored local library.
4. OPML import/export is local. Partial import is shown inside the existing modal as `Import completed` with exact imported/skipped counts and `Done`; files over 5,000,000 bytes are rejected before parsing.
5. Smart Listening is a fully automatic background function. The user cannot enable or disable it, set an episode limit, select Wi-Fi-only behavior, or configure cleanup. There is no manual Download action on subscription episode cards.
6. SOCKS5 proxy configuration supports multiple saved profiles (name, `host:port`, optional username and password) managed through Settings:
   - Settings renders a grouped card with a master switch ("Use SOCKS5 proxy"), active server selection ("Choose proxy server" / "Current - <Name>"), and an "Add new proxy" button. If enabled with no servers configured, an inline prompt "No proxy set up. Add at least one to enable proxy routing" is shown.
   - Server selection opens a "Choose proxy server" bottom sheet listing all saved profiles. The active server is indicated by accent text color without radio buttons; each row contains an edit icon (pencil) to navigate to edit mode. Selecting a server immediately initiates a background connection health check.
   - Adding a profile uses a dedicated "Add proxy server" screen with back navigation, inputs for `Server name`, `Proxy address:port`, optional `Username`, optional masked `Password` (with visibility toggle), and a `Save` button. Clicking "Save" immediately pops back to the previous screen without blocking the user.
   - Editing uses a dedicated "Edit proxy server" screen with "Save changes" and a red "Delete server" action.
   - Validation requires a non-empty server name, valid `host:port` (1–65535), and paired credentials: if `Username` is provided, `Password` is strictly required (and vice versa). An open proxy with both fields empty is permitted.
   - Background connectivity check & error handling:
     - When saving an added or edited server, a background probe (`ProxyHealthService`) tests SOCKS5 connectivity without direct fallback.
     - While checking the active server, the subtitle displays `"Connecting..."`.
     - If the background check fails, a top notification banner appears with the error message and an "Edit" button to quickly return to configuration.
     - If the active server fails or drops during runtime (detected via `DynamicProxySelector.connectFailed`), the subtitle under "Choose proxy server" displays `"<Name> cant connect to proxy"` in destructive red (`#f83d41`), or `"No internet connection"` if device is offline.
     - Traffic policy: To avoid stalling playback or background synchronization on proxy drops, OkHttp allows transparent direct connection fallback while maintaining the visible warning state in Settings.
7. The first bottom-navigation destination is `Player`; it opens the single Player/Now playing screen. The default launch destination is Subscriptions.
8. Episode actions are inline on Player and Subscriptions cards. Bottom sheets remain for playback speed; Add podcast remains a modal overlay/card flow.
9. Subscription episodes cannot be played before they are added to the local playlist. Podcast artwork has no separate detail-screen navigation in the current MVP.
10. Links in Show notes open through the Android system browser.
11. Media notification and lock-screen controls expose Play/Pause only, together with episode and podcast metadata.
12. Playback completion is explicit. Ordinary progress, including pause or seek inside the final 15 seconds, never marks an episode listened. Only a Media3 natural-completion event performs completion cleanup and next-item behavior.
13. Time and duration formatting throughout the app (Player elapsed and remaining time labels, episode card durations, and playlist queue summary) follows a unified standard: `mm:ss` (e.g., `23:14`, `05:03`) when duration is under 1 hour, and `h:mm:ss` (e.g., `1:25:39`) when duration is 1 hour or more. Player labels show elapsed time on the left and `max(duration - position, 0)` remaining time on the right.
14. Settings displays only `Current app build: <versionName>` for build identity. New handoff APKs increment both patch `versionName` and monotonically increasing `versionCode`.
15. Release acceptance uses the minified `com.paab.app` APK and validates local persistence, real feeds, Smart Listening, proxy modes, Media3 lifecycle, and process recreation without any production-server switch.
16. Audiobooks support standalone offline playback directly from local device storage using Android Storage Access Framework (`OpenDocumentTree`). File scanning uses direct `ContentResolver.query` with a library limit of 2,000 files and max directory depth of 3 levels (`Root` -> `Author` -> `Book` -> `Files`).
17. Strictly Read-Only policy: `SmartListeningManager` and playback completion handlers must never delete or modify local audiobook files or folders on disk.
18. Unified seek step is -15s rewind and +30s fast-forward for both podcasts and audiobooks across all player controls.
19. Separate default playback speed: Audiobooks default to 1.0x; podcasts default to 1.3x. Changes persist independently in DataStore.
20. Bottom navigation exposes 5 destinations: `Player`, `Podcasts`, `Abooks`, `Settings`, `Add`.
21. Player secondary actions: Podcasts display "Show notes"; multi-file audiobooks display "Show chapters"; single-file audiobooks hide both secondary actions.
22. Dynamic 2-track sliding window (`[Current, Next]`) in Media3 ExoPlayer provides gapless chapter transitions and bounded memory footprint.
23. Room v3 schema with polymorphic `playlist_items` (`CHECK ((episode_id IS NOT NULL AND audiobook_id IS NULL) OR (episode_id IS NULL AND audiobook_id IS NOT NULL))`), `audiobooks`, `audiobook_tracks`, and `audiobook_playlist_tracks`.
24. UI components and screens for audiobooks strictly use the `paab dark mode` palette (`DarkBackground` #1C1F24, `DarkCard` #25292C, `DarkMuted` #2D3237, `DarkForeground` #F7FFFA, `DarkPrimary` #077B50 / `DarkRing` #16A26A).

There are no known unanswered product questions blocking the functional scenario audit.

## Verification ledger

This ledger records why scenario statuses changed. Git remains the change history for the document itself.

Backend-client evidence below is retained only to explain the repository history. It does not verify the standalone Room/RSS/Smart Listening architecture.

<details>
<summary>Show retired backend-client evidence</summary>

| Evidence ID | Date | Scope | Result/source |
|---|---|---|---|
| EV-4.1 | 2026-07-16 | `APP-01`, `APP-02`, `APP-06`–`APP-10` | Stage 4.1 real test-backend session/startup matrix, lifecycle checks, and auth contract/Compose evidence recorded in `docs/android-delivery-plan.md` |
| EV-4.2 | 2026-07-16 | `ADD-02`–`ADD-05`, `SUB-05`–`SUB-11` | Stage 4.2 temporary RSS fixture, real backend refresh success/failure/recovery, filters, and artwork success/fallback |
| EV-4.3 | 2026-07-16 | `EPS-01`–`EPS-04`, `EPS-09`, `EPS-11`, `HOM-08`, `HOM-09` | Stage 4.3 three-episode fixture, authoritative playlist/mark-all/show-notes results, real drag reorder, and offline rollback |
| EV-4.4 | 2026-07-16 to 2026-07-19 | `HOM-04`, `HOM-05`, `PLY-03`, `PLY-06`–`PLY-08`, `PLY-12`; historical evidence for the retired threshold contract | Stage 4.4 authenticated MP3 fixtures, durable sync recovery, seek/speed/progress evidence, and the backend completion rule then in force; commits `0f1a0dc` and `47c73f0`. Current explicit-completion evidence for `PLY-10`/`PLY-11` is recorded in `EV-M3` |
| EV-PROD | 2026-07-19 | `REL-10` baseline evidence only | Minified release startup defect fixed in commit `d755f99`; the release build reached production server `5050`. The row remains Specified until the complete approved production smoke path is executed |
| EV-PROD-PREFLIGHT | 2026-07-26 | `REL-10` partial preflight | Release APK built from Android HEAD `8bdb68d`, package `com.prod.mpod`, version `1.0.11 (12)`, min SDK 34, target SDK 36, size 5,879,637 bytes, SHA-256 `d07037fe533835f9cf3a9c7322424164230969d5010bc9ba28e56fcee259da57`. Static inspection found production `192.168.0.222:5050` and no `5051`. APK Signature Scheme v2 verification passed for the local-network acceptance artifact. The APK installed on the physical phone, reported the expected package/version, reached production Login, and therefore established `5050` connectivity. Authenticated production smoke remains required before `REL-10` can be promoted. |
| EV-W1 | 2026-07-19 | `APP-05`, `NAV-01`–`NAV-05` | Blank Login/Setup dispatch tests; all-destination bottom-nav test; real `5051` login to Subscriptions; Home/Settings/Add navigation; system Back; background restore; and process recreation on Pixel 9. Full gate: 94 unit, 44 connected, debug/release lint and APK assembly |
| EV-W1-PARTIAL | 2026-07-19 | `APP-12` remains Specified; partial evidence for `APP-03`, `APP-04`, `APP-11` | Isolated HTTP connected tests protected `setupRequired → register` and the initial failed-logout recovery path; backend router tests protected real first setup. Shared `5051` was not reset or forced to fail at this point, and `APP-12` still required its final release/device backup smoke check. `APP-11` was subsequently promoted by `EV-W14`; `APP-03` and `APP-04` were completed on an isolated real backend by `EV-W16` |
| EV-W2 | 2026-07-19 | `ADD-01`, `ADD-06`–`ADD-12` | Compose/ViewModel and multipart contract coverage plus real Pixel 9 emulator checks against `5051`: mode switching without submission; picker cancellation; mixed OPML result `1 imported / 1 skipped`; repeat result `0 / 2`; local 5,000,001-byte rejection; invalid-OPML error followed by successful retry; and double-submit plus background/restore during a five-second RSS request producing exactly one subscription. Process loss while the document picker was open produced no crash, import, or false result. Temporary subscriptions were removed. Full gate: 94 unit, 48 connected, debug/release lint and APK assembly |
| EV-W3 | 2026-07-19 | `SUB-13`, `SUB-15`–`SUB-17` | Real `5051` checks with a temporary feed: a slow Refresh all stayed visibly running and non-repeatable across background/restore until backend completion; failed final unsubscribe during a connectivity interruption kept the podcast visible and `Try again` repeated DELETE immediately and removed only that podcast. Earlier real Undo/final-countdown evidence remains applicable. A lifecycle reload bug that cleared active mutation guards and an incorrect unsubscribe Retry route were fixed. Full gate: 95 unit, 53 connected, debug/release lint and APK assembly |
| EV-W3-PARTIAL | 2026-07-19 | Historical partial evidence for `SUB-01`–`SUB-04`, `SUB-12`, `SUB-14` | Compose/state tests protected loading without mutation actions, load-error Retry, both empty-library add paths, distinct caught-up/Show all behavior, refresh failure UI, and scoped episode failure with another usable podcast. The remaining evidence was subsequently completed by `EV-W13`, `EV-W15`–`EV-W18` |
| EV-W5 | 2026-07-19 | `SET-01`–`SET-09` | Independent refresh/proxy loading and failure instrumentation; unchanged-save suppression; failed-save exact retry; confirmed-save/status-failure retention; unconfigured/off/running/unknown/error proxy states; Material 12-hour picker cancel; real Pixel 9 `04:00 → 04:05 → 04:00` save/restore; real proxy `on → off → on`; re-entry reload and empty crash buffer. Full gate: 97 unit, 74 connected, debug/release lint and APK assembly |
| EV-W6 | 2026-07-19 | `SET-12`–`SET-15` | Android provider success/cancel/HTTP failure/write failure/duplicate-submit/resume-race instrumentation; real DocumentsUI save produced `paab-subscriptions.opml`, not `.opml.xml`; its 269 bytes matched the authenticated `5051` response exactly and parsed as XML. Test UI displayed version/code, Test, package, `5051`, and backend commit; unit mapping covers the production package and the minified release APK compiled successfully. Full gate: 99 unit, 81 connected, debug/release lint and APK assembly |
| EV-W6-PARTIAL | 2026-07-19 | `SET-10`, `SET-11` remain Specified | Pixel 9 emulator clean-data launch followed system Dark; explicit Light and Dark each survived force-stop, and the emulator/test data were restored to system Light/System. Physical-device evidence is intentionally deferred to the final phone pass, so these rows were not promoted |
| EV-W7 | 2026-07-21 | `HOM-10`, `SYN-01`–`SYN-04` | Pixel 9 and real `5051` multi-client checks: background queue reorder and speed change were applied on foreground while the valid active episode kept playing; foreground backend changes caused no immediate interruption or polling update, then entering Subscriptions applied both; externally marking the active episode listened cleared backend active/queue state and Android reconciled to the next episode paused without autoplay. Android now reconciles backend speed with queue invalidations from Home and Subscriptions while preserving a pending local speed write. Backend queue `[16,18,26]`, null active, speed `1.3x`, listened flags, and playback position were restored. Full gate: 101 unit, 82 connected, debug/release lint and APK assembly |
| EV-W8 | 2026-07-21 | `PLY-11`, `PLY-13`, `PLY-19`; partial `PLY-09` | Authenticated 20/60/20-second MP3 fixture on Pixel 9 and real `5051`. Online natural completion moved from A to B playing. With network denied only to paab, B started from buffer while backend remained active A and A completion persisted on disk; after recovery pending cleared, backend removed A and selected B, and MediaSession continued B instead of being hijacked. A race that classified a playing request from post-response state was fixed by retaining submission-time state. Finishing sole C cleared backend active/queue and MediaSession; a stale Home card exposed and fixed missing service-to-Home completion invalidation. Redundant paused reconciliation writes are suppressed. Temporary podcasts were removed and Planet Money queue `[16,18,26]`, null active, positions `51/242`, and speed `1.3x` were restored. `PLY-09` remains Specified only because its required physical-phone evidence is deferred. Full gate: 103 unit, 83 connected, debug/release lint and APK assembly |
| EV-W9 | 2026-07-22 | `REL-03` | A real persisted Android session was invalidated through `POST /api/auth/logout` on test backend `5051` while Settings remained open. Saving a locally selected `04:05` received an authenticated `401`; Android immediately stopped playback, cleared the persisted cookie, replaced the authenticated shell with Login, and did not retain the failed mutation. An independent authenticated backend session confirmed `dailyRefreshTime` remained `04:00`. Login succeeded again afterward and the crash buffer was empty. Policy, real-interceptor, launch-navigation, and cookie-clearing tests protect the path. Full gate: 105 unit, 87 connected, debug/release lint and APK assembly |
| EV-W9-PARTIAL | 2026-07-22 | `REL-13` remains Specified | The shared core client now has one explicit 30-second call deadline with matching connect/read/write limits. Instrumentation verifies the production client values and a controlled delayed Settings save verifies truthful timeout termination, duplicate-submit blocking, unchanged confirmed state, and successful retry. A real 30-second `5051` path was not manufactured by pausing or disrupting the shared backend, so the required E2E evidence is still incomplete and the row was not promoted |
| EV-W10 | 2026-07-22 | `REL-04`, `REL-05`; partial `REL-13` | All response roots used by startup, Home, Subscriptions, Settings, OPML, playback queue, and playback-sync confirmations now distinguish a missing payload from a valid empty value. Structured backend errors remain user-facing, malformed/empty 2xx responses cannot invent successful state, and retries preserve authoritative data. Pixel 9 through an isolated QA proxy showed the exact structured `503` message, a stable `Could not load podcasts.` result for malformed `200`, and successful Home recovery through Retry without changing the shared backend. Existing real offline/slow/lifecycle evidence plus the controlled 30-second client, delayed-save termination, duplicate-write blocking, and recovery cover `REL-05`. Playback sync keeps malformed confirmations retryable. The proxy stopped receiving emulator traffic during the attempted manual timeout pass, so that attempt is not counted as E2E evidence and `REL-13` remains Specified. Full gate: 109 unit, 91/91 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W11 | 2026-07-22 | `REL-01`, `REL-02`, `REL-06` | Busy state for login/register, Add podcast/OPML, refresh-all/per-podcast refresh, unsubscribe, Mark all listened, and Home reorder is now claimed synchronously before coroutine dispatch, so immediate duplicate calls cannot enter the request queue. Add podcast mode and RSS draft are owned by an activity-scoped ViewModel and `SavedStateHandle`; Settings draft time and open picker use saveable state. State-restoration and delayed-request tests cover drafts, modal intent, no false submission, and exactly-one dispatch. On Pixel 9 using the current `com.prod.mpod.test` package, RSS draft, OPML mode, and the open TimePicker survived real rotation without submission/save. Force-stop at `13 sec` in the Planet Money unsubscribe Undo window, followed by a wait past the original deadline and relaunch, kept `1 podcast`, restored no stale Undo, and dispatched no delayed deletion. Earlier observations from the unrelated legacy `com.prod.mpod` package were discarded. Full gate: 109 unit, 99/99 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W12 | 2026-07-22 | `PLY-05`; partial `PLY-01`, `PLY-02`, `PLY-04` pending physical-phone evidence | The current `com.prod.mpod.test` build played real Planet Money audio, changed Play to Pause after buffering, paused at `2:03` with backend position `123`, and resumed the same episode. A 75% tap moved to `21:29` and stored `1283`. A real backward drag exposed that the progress bar dispatched a seek for every pointer event, serializing many playback writes and leaving backend position stale. The bar now previews drag locally and emits exactly one final seek on release; connected tests require one callback for tap and drag. Repeating the 75% → 40% drag while paused moved UI to `11:24` and backend to `684`. Rewind 10 showed `0:41` locally while backend correctly retained `51` under the documented sub-30-second rule; force-stop/relaunch restored `0:51` without autoplay. Position was returned to `51` after QA and the crash buffer was empty. `PLY-01`, `PLY-02`, and `PLY-04` retain complete contract/UI/emulator evidence but remain `Specified` because their rows explicitly require the deferred physical-phone check. Full gate: 109 unit, 99/99 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W13 | 2026-07-26 | `SUB-01`; partial `REL-07` pending physical-phone evidence | A cold real login on the current `com.prod.mpod.test` build against `5051` visibly passed through `Loading subscriptions`; the frame contained no Refresh, Unsubscribe, Mark all listened, or episode actions, then resolved to the authoritative one-podcast library. The connected loading-state test independently proves those mutation actions are absent. For `REL-07`, a new connected regression renders 80 unlistened episodes, scrolls semantically to the last long-titled row, and proves Add to playlist dispatches only episode `1080`. On Pixel 9, the real 350-row unlistened Planet Money list was deeply scrolled to the 75-character episode `Everything’s more expensive!! Pet care!! Concert tickets!! (Two Indicators)` (`episodeId=73`). Its options remained reachable; Add to playlist produced exact backend order `[16,18,26,73]`, the same row immediately exposed Remove from playlist, and removal restored `[16,18,26]`. No unrelated backend state changed, emulator network conditioning was restored to normal, and the crash buffer was empty. `REL-07` remains `Specified` because its row explicitly requires the deferred physical-phone check. Full gate: 109 unit, 100/100 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W14 | 2026-07-26 | `APP-11` | Connected launch tests cover both `503` and a refused logout connection. They immediately call Logout twice to prove one HTTP mutation, preserve the unavailable state, and recover through an authoritative authenticated session response after the test server returns. On Pixel 9 against real `5051`, the emulator network was disabled only after authenticated Settings had loaded. Logout showed `paab is not reachable` rather than Login, retained the non-empty persisted cookie store, and exposed Retry. After network restoration, Retry returned directly to the authoritative one-podcast Subscriptions screen without credentials. Emulator connectivity was restored and the crash buffer was empty. Full gate: 109 unit, 101/101 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W15 | 2026-07-26 | `SUB-02` | A connected ViewModel regression starts with a structured initial `503`, proves that no library is invented, retries the exact load, and reaches the authoritative podcast/episode state. The existing Compose test performs the visible `Try again` gesture. On Pixel 9, a host-only HTTP proxy passed authentication and every unrelated request through to real `5051` while returning `503 Controlled backend failure` only for the initial `GET /api/podcasts`. Subscriptions showed that exact error and `Try again`, never exposed mutation actions, then the real gesture after passthrough restoration loaded the authoritative one-podcast Planet Money library without restarting or changing backend state. The emulator proxy was cleared, direct backend access restored, and the crash buffer was empty. Full gate: 109 unit, 102/102 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W16 | 2026-07-26 | `APP-03`, `APP-04`, `SUB-03`, `HOM-02` | A clean temporary SQLite database and the actual parent-project backend ran on isolated port `15051`; a host-only proxy routed the test APK's expected `5051` address to that instance without touching shared state. The real session response reported `setupRequired:true`; Pixel 9 showed Setup with no Login substitute. One Create account gesture produced exactly one `POST /api/auth/register`, one user, one session, a non-empty persisted cookie store, and authenticated Subscriptions. The backend remained at zero podcasts. Both Subscriptions and Home showed the distinct no-podcast state; Add RSS feed opened the RSS mode and Import OPML opened the OPML mode from each screen without submission. Connected coverage immediately invokes Register twice and requires one request, while existing Home/Subscriptions Compose tests dispatch both empty-state actions. The isolated backend/proxy were stopped, its cookie/app data cleared, direct `5051` connectivity restored, and the crash buffer was empty. Full gate: 109 unit, 102/102 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W17 | 2026-07-26 | `SUB-04`, `SUB-14` | The actual backend ran on a new temporary database with two locally served RSS feeds. A host-only proxy returned a controlled `503` only for Alpha's episode endpoint while every other request reached the isolated backend. Pixel 9 showed the failure on Alpha's card and its scoped episode message; swiping to Beta still showed the real healthy episode and actions. After passthrough restoration, the visible Try again reloaded both podcasts, removed the global/scoped errors, and restored Alpha's episode without losing Beta. A new connected ViewModel regression preserves the same partial state and exact recovery. Both backend podcasts were then authoritatively marked listened; after a real force-stop/relaunch, Subscriptions displayed `All caught up`, not the empty-library state. Tapping Show all restored the listened Alpha episode and changed the header action to Show unlistened. Existing contract/Compose coverage protects filtering and the gesture. The isolated backend, RSS server, and proxy were stopped, test app data cleared, direct `5051` restored, and the crash buffer was empty. Full gate: 109 unit, 103/103 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W18 | 2026-07-26 | `SUB-12`, `REL-13` | An isolated actual backend with two controlled RSS feeds accepted Refresh all, kept the library usable while the async job ran, and entered its real retry path when Beta failed. Unit polling coverage and a connected terminal-job regression require the backend `failed`/`lastError` result to stop the spinner, expose the exact job error, retain the loaded podcast and episode, and dispatch one refresh job. Auditing the initial authenticated load exposed duplicate Home/Subscriptions request chains caused by `init` plus the first lifecycle resume; both ViewModels now claim a synchronous in-flight guard, with immediate-double-call regressions. A host-only proxy then delayed the real test backend's single `GET /api/podcasts` for 35 seconds. Cold launch plus background/foreground stayed on `Loading subscriptions` with no mutation actions and did not issue another request; the 30-second client deadline produced `Could not load subscriptions.` and `Try again`. Returning the proxy to passthrough and tapping that UI-derived action restored the authoritative one-podcast Planet Money library. The proxy and test data were cleared, direct `5051` restored, and the crash buffer was empty. Full gate: 109 unit, 106/106 connected, debug/release lint, debug/test APKs, and minified release APK |
| EV-W19 | 2026-07-26 | `PLY-01`, `PLY-02`, `PLY-04`, `PLY-09`, `PLY-17`, `PLY-18`, `SET-10`, `SET-11`, `REL-07` | Physical Xiaomi `23021RAA2Y` on Android 15 ran the current test APK against `5051`. System Dark was followed on a clean install; explicit Light and Dark each persisted through force-stop. Real Planet Money playback changed Play/Pause and MediaSession state, retained/synced position, and a 75% progress tap stored the authoritative `1299`. Natural completion marked episode 16 listened, removed it from the queue, and auto-started episode 18. Background and lock-screen metadata remained correct. The first phone pass exposed Previous/Next controls that violated the Play/Pause-only decision; MediaSession commands are now restricted for the notification controller, a connected regression protects the command set, and the rebuilt APK showed only Pause in both notification and lock screen. Stopping the service/app after confirmed progress restored episode 18 at the backend-confirmed position, paused and without autoplay. The real 360-row subscription list was deeply scrolled; the options menu remained reachable for `Strange threadfellows: How the U.S. military shaped what we all wear` and exposed the intended episode actions. Audio-focus and noisy-route rows remain open until their dedicated physical checks are conclusive. Full gate: 109 unit, 107/107 connected, debug/release lint, debug/test APKs, and minified release APK. |
| EV-W20 | 2026-07-26 | `PLY-14` | A temporary LAN proxy accepted traffic only for test backend `192.168.0.222:5051` and returned controlled `503` responses only for episode audio. On the physical Android 15 phone, a cold player at confirmed `9:18` made four real attempts for episode 18, then Home showed `Could not play this episode. Check its audio source and try again.`, Play remained available, and MediaSession reported a source error at the retained position. After the proxy returned to passthrough, the real Play gesture on the shifted error-state UI cleared the error and resumed the same episode at 1.3x without restart. Backend remained active on episode 18 with queue `[18,26]`; only ordinary played progress advanced. The phone proxy was cleared and the restricted process was stopped. |
| EV-W21 | 2026-07-26 | `APP-12`, `PLY-15` | On the physical phone, Logout removed paab's MediaSession and opened Login. A force-stop/cold relaunch stayed on Login. Clearing the test package and launching cold again also stayed on Login; no cookie/session preferences returned, while the backup/transfer XML exclusion remains protected by connected coverage. Test login was then restored with the agreed `t/123`. For audio focus, paab played episode 18 while Chrome opened a LAN-only 20-second WAV fixture. A real Chrome Play gesture acquired full `AUDIOFOCUS_GAIN`; Chrome MediaSession became playing and paab immediately became paused at the retained position with no error. Pausing Chrome and returning to paab did not incorrectly auto-resume after that permanent focus loss. The temporary audio server was stopped; Chrome itself was not force-stopped. |
| EV-W22 | 2026-07-26 | `PLY-16` | On the physical Android 15 phone, `HL S3` was the active A2DP route, Bluetooth reported `mIsPlaying:true`, STREAM_MUSIC selected `bt_a2dp`, and paab MediaSession played episode 18 at 1.3x. The product owner physically disconnected the headphones. Bluetooth became disconnected with no active device and STREAM_MUSIC returned to speaker, but paab immediately entered PAUSED at retained position `799174`; Home showed Play and no player error. Audio therefore did not continue unexpectedly through the speaker and the player remained recoverable. |
| EV-W23 | 2026-07-26 | `REL-10` | The minified `com.prod.mpod` release ran the approved authenticated smoke path on Xiaomi `23021RAA2Y`, Android 15, against production `5050`. Login restored the real eight-podcast library; Home restored the four-item queue and 1.3x speed. Subscriptions, Settings refresh/proxy/theme data, playback, speed change/restore, MediaSession, and background playback passed. Sustained playback exposed an R8-only crash: Gson lost the anonymous generic `TypeToken`, pending playback reloaded empty, and `submitPlayback` dereferenced the missing value. Persistence now deserializes a concrete array and sync falls back to the submitted request; the rebuilt minified APK played through repeated 15-second sync intervals without a new crash. Production also exposed that restricting the notification controller did not restrict DefaultMediaNotificationProvider actions for a multi-item queue; a provider-level filter now publishes exactly one Play/Pause action. Completing `Children in warzones` removed it from the backend queue, changed the count from four to three, and selected `Podlodka #486 – Spec-Driven Development` next without autoplay. Full gate after the fixes: 110/110 unit, 107/107 connected, debug/release lint, debug/test APKs, and minified release APK. `REL-10` is Verified; `REL-12` remains for immutable artifact metadata and handoff. |
| EV-W24 | 2026-07-26 | `REL-12` | Final acceptance artifact `app/build/outputs/apk/release/app-release.apk` was rebuilt from Android revision `67ad83ff3c650b830bb8b1b3d58aadaf83e7bf82`, installed successfully on the physical phone, retained the authenticated production session, and reopened the authoritative subscription state. Package `com.prod.mpod`, version `1.0.11 (12)`, min SDK 34, target SDK 36, size 5,879,637 bytes, SHA-256 `a693235de4645ae925d9be9e198ea75e4865c0b249bd0b521338b97d65b60e44`, production endpoint `192.168.0.222:5050`, backend baseline `ac8a679f3dd38cbd800cb535f3b7eff5bc61b312`, APK Signature Scheme v2. The local-network release setup is accepted for the current scope; `DLD-01`–`DLD-09` are explicitly deferred pending redesign. All 118 in-scope scenarios are Verified and nine are Deferred; no scenario remains Specified, Open, or Failed. |
| EV-M1 | 2026-07-27 | Maintenance evidence for `SUB-07`, `SUB-08`, `SET-01`, `SET-15`, `NAV-02`, `HOM-10`, `PLY-17`, and `SYN-01`–`SYN-04` | Product-owner review exposed authenticated artwork failures, UTC scheduler display, excess Settings build metadata, navigation jank, and an audible interruption when entering Home/Subscriptions. Commit `7810855` uses the backend image endpoint with the authenticated shared image loader, formats scheduler instants in the device zone, and shows only `Current app build`. Commit `a72145b` skips ExoPlayer queue rebuild/prepare when queue and active item are unchanged, moves subscription loading off the UI dispatcher, removes unnecessary navigation transitions, memoizes visibility filtering, and preserves loaded Home content during refresh. Full gate: 117/117 unit, 107/107 connected, debug/release lint, debug/release APK assembly. Pixel 9 emulator retained a continuously `PLAYING` MediaSession with advancing position across repeated Home/Subscriptions/Settings transitions. The product owner reviewed the corrected application and reported the changes acceptable. This maintenance evidence does not replace the wave-24 production artifact metadata or checksum. |
| EV-M2 | 2026-07-28 | Build/release maintenance evidence for `REL-12` | GitHub automation was consolidated into one Release workflow using JetBrains Runtime 21. It preserves unit tests, Android-test APK compilation, Debug/Release lint, reports, and minified Release assembly while taking `versionName` and `versionCode` from Gradle. The separate quality/emulator workflow was removed by product-owner decision; connected device tests remain a local/manual gate. Production no longer constructs OkHttp BASIC request logging, and focused tests retain that logging only for Debug. The exact workflow commands passed locally under Android Studio JBR 21: 119/119 unit tests, Android-test APK compilation, Debug/Release lint, and Release assembly. Static artifact inspection confirmed package `com.prod.mpod`, version `1.0.12 (13)`, no debuggable manifest flag, and no `HttpLoggingInterceptor` symbol after R8. This maintenance evidence does not replace the wave-24 acceptance APK revision or checksum. |
| EV-M3 | 2026-07-28 | Playback completion contract maintenance for `PLY-10`, `PLY-11` | Test backend `5051` was updated from stale build `e831ed9` to backend commit `6c0ce47`. A direct `completed:false` probe at 20/30 seconds retained the episode and position. Pixel 9 then paused a real fixture at 21/30; backend stored ordinary progress and kept it unlistened/in playlist. Natural completion of the last item consumed backend `nextEpisodeId`: a fallback without playback state started from zero, while a fallback with authoritative 120/600-second state initially exposed an Android bug by starting at zero. Queue target resolution now restores the backend saved position and the repeated E2E opened exactly at `2:00`. The same pass exposed Play/Pause using `isPlaying` during buffering; the UI and action now follow `playWhenReady`, so Pause remains truthful while buffering. Old client-side 15-second reconciliation was removed. Full gate: 121/121 unit tests, 107/107 connected Pixel 9 tests, Debug/Release lint, and minified Release assembly. Temporary fixture state was removed and the original test playlist/active state was restored. |
| EV-M4 | 2026-07-29 | Subscriptions continuity evidence for `SUB-18` | A session-scoped in-memory cache now distinguishes first load from confirmed empty state, renders cached subscriptions immediately during silent reconciliation, retains cached content on refresh failure, and clears on logout/login/register/session expiry. Focused recreation, failure, and session tests passed, followed by the full 122/122 unit and 109/109 connected gates, Debug/Release lint, and minified Release assembly. On Pixel 9, a two-second emulator network delay showed `Loading subscriptions` on cold process launch without `No podcasts`, then retained the one-podcast library during a delayed Settings → Subscriptions return. No production backend mutation was performed. |

</details>

### Current standalone evidence

| Evidence ID | Date | Scope | Result/source |
|---|---|---|---|
| EV-STANDALONE | 2026-08-25 | `APP-01`–`APP-04`, `NAV-01`–`NAV-05`, `ADD-01`–`ADD-12`, `SUB-01`–`SUB-18`, `EPS-01`–`EPS-13`, `HOM-01`–`HOM-11`, `PLY-01`–`PLY-19`, `DLD-01`–`DLD-07`, `SET-01`–`SET-11`, `REL-01`–`REL-07` | Converted app into standalone player `paab`. Replaced backend client with Room local DB (`PaabDatabase`), XML-based RSS/Atom feed parser (`RssFeedParser`), OPML import/export engine (`OpmlParser`), `SmartListeningManager`, and Jetpack DataStore preferences (`AppSettingsDataStore`). Removed all remote auth/session dependencies (commits `8a25520`, `5f72581`). |
| EV-HARDENING | 2026-08-27 to 2026-08-28 | `HOM-08`, `SET-03`, `SET-10`, `SET-11`, `ADD-04`, `REL-02`, `REL-03` | Hardening and bugfixes: atomic Room `@Transaction` for playlist reordering (`4130c7e`), RFC-822/ISO-8601 thread-safe date parsing with epoch fallback (`2825efd`, `4e8bc56`, `f54cd4e`), OkHttp client caching (`f54cd4e`), feed URL normalization for duplicate checks (`dd7aa5a`), DataStore theme migration (`ac5a9fd`, `0de5260`), 48dp `PaabSwitch` touch target (`345f347`), and JVM unit test suite (`bdf4d06`, `2a936b0`). |

## Execution order

After the product owner reviews this map, work proceeds in functional waves:

1. Audit P0/P1 scenario rows against existing evidence; do not rerun unchanged evidence without a dependency reason.
2. Execute unknown and high-risk scenarios end-to-end, recording `Verified`, `Failed`, and the exact evidence.
3. Fix failed scenarios in small scenario-scoped commits, then rerun that scenario and affected regression paths.
4. Run the cross-cutting reliability matrix.
5. Build the minified `com.paab.app` release APK and perform the approved standalone smoke pass on a physical phone using real feeds, local downloads, and the supported proxy modes.

Each implementation batch ends with a scoped commit and report. The next batch does not start until approval, unless the product owner explicitly authorizes completing a whole named wave without intermediate confirmation.
