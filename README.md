# paab — Offline Podcast & Audiobook Player for Android

**paab** is a fully standalone, locally-first Android podcast and audiobook player designed for privacy, reliability, and seamless offline playback. No account required, no cloud sync—just download, listen, and manage your media on your device.

---

## Features

### 📻 Podcast Playback
- **Direct RSS Subscription**: Add podcasts via RSS feed URLs or bulk-import OPML files
- **Smart Listening**: Automatic background downloading of new episodes to your device (no manual management)
- **Offline Playback**: Play downloaded episodes anywhere, anytime—no internet connection required
- **Local Persistence**: All subscriptions, episodes, and playback positions stored in Room database on your device
- **Feed Refresh**: Manual or scheduled background refresh of all subscribed podcasts

### 📚 Audiobook Support
- **Local Library**: Browse and play audiobooks stored on your device via Android Storage Access Framework (SAF)
- **Multi-File & Single-File**: Support for both multi-track audiobooks (folder structure: `Author/Book/Track1.mp3`) and single-file `.m4b` / `.mp3` audiobooks
- **Chapter Scanning**: Automatic extraction of book metadata and cover art from embedded ID3v2 / MP4 tags or directory structure
- **Gapless Playback**: Seamless chapter transitions with dynamic 2-track buffering via Media3 ExoPlayer
- **Read-Only Protection**: Local audiobook files are never modified or deleted by the app—your library is permanently safe

### ▶️ Advanced Playback
- **Media3 ExoPlayer**: Professional-grade audio playback with precise seeking and speed control
- **Playback Speed**: Independent speed settings for podcasts (default 1.3x) and audiobooks (default 1.0x)
- **Seek Controls**: Rewind 15 seconds / Fast-forward 30 seconds (unified across all media)
- **Time Jump**: Tap elapsed time to open a numeric input dialog and jump to an exact position
- **Audio Focus Aware**: Pauses playback when headphones disconnect or another app requests audio focus
- **Background Playback**: Continues playing with media controls on lock screen and system notification
- **Queue Reordering**: Drag-and-drop to rearrange your playlist; order persists to disk

### 🎵 Queue & Playlist Management
- **Flexible Queue**: Add/remove podcasts and audiobooks to a unified playlist
- **Persistent State**: Queue, playback position, and active episode survive app closure and process recreation
- **Mark Listened**: Automatically mark episodes listened when finished, or manually toggle any time
- **Undo Support**: 15-second undo countdown on destructive actions (unsubscribe, mark all listened) with visual banner
- **Show Notes**: View episode descriptions with HTML rendering and clickable links

### 🌐 Network & Proxy
- **Direct RSS Fetching**: Fetch and parse RSS 2.0 / Atom feeds directly with built-in resilience to malformed XML
- **SOCKS5 Proxy Support**: Configure one or more named proxy profiles with optional username/password authentication
- **Proxy Health Checks**: Background connectivity probes verify proxy availability
- **Fallback Routing**: Transparent direct fallback if proxy becomes unavailable, with visible warning state in Settings
- **Network Recovery**: Graceful error handling if network drops during feed refresh or playback

### 🎨 User Experience
- **Bottom Navigation**: 5-destination navigation: Player, Podcasts, Audiobooks, Settings, Add podcast
- **Mini Player**: Compact floating controls on non-Player screens for quick playback management (-15s, Play/Pause, +30s)
- **Theme Support**: Follow system theme (light/dark) or override with explicit Light/Dark mode
- **Compose UI**: Modern Jetpack Compose UI with Material 3 design system
- **Status Banners**: Notifications and error messages rendered at top of screen with undo actions where applicable

### ⚙️ Settings & Configuration
- **Theme Mode**: System, Light, or Dark (persisted to DataStore)
- **Auto Refresh**: Configure automatic background feed refresh timing
- **OPML Export**: Export all subscriptions as OPML file to any storage location
- **Proxy Management**: Add, edit, or delete SOCKS5 proxy servers with inline health status
- **Build Info**: View current app version and build number

---

## Technical Stack

### Architecture
- **Kotlin + Jetpack Compose**: Modern UI framework with reactive state management
- **Room Database**: Local SQLite persistence with complex transactions and reactive Flows
- **Hilt Dependency Injection**: Modular, testable component graphs
- **WorkManager**: Background tasks for feed refresh and Smart Listening downloads
- **Media3 ExoPlayer**: Professional-grade audio playback with MediaSession for lock-screen controls
- **DataStore Preferences**: Type-safe, coroutine-friendly preferences storage
- **OkHttp**: HTTP client with SOCKS5 proxy support

### Database Schema (Room v3)
- **podcasts**: Subscription metadata (title, artwork URL, RSS URL, last refresh time)
- **episodes**: Episode metadata with listened/played state and progress
- **playlist_items**: Polymorphic queue entries (can reference episodes or audiobooks)
- **audiobook_playlist_tracks**: Chapter-level queue entries for multi-file audiobooks
- **audiobooks**: Audiobook metadata (title, author, cover art, SAF URI)
- **audiobook_tracks**: Individual audio files within an audiobook

### Key Dependencies
- `androidx.room:room-runtime` — Local database
- `androidx.work:work-runtime-ktx` — Background task scheduling
- `androidx.media3:exoplayer` — Audio playback engine
- `androidx.media3:session` — Media session and lock-screen controls
- `com.google.dagger:hilt-android` — Dependency injection
- `com.squareup.okhttp3:okhttp` — HTTP client with proxy support
- `io.coil-kt:coil-compose` — Image loading and caching
- `androidx.navigation:navigation-compose` — Navigation framework

---

## Project Structure

```
app/
├── src/main/
│   ├── java/com/paab/app/
│   │   ├── data/
│   │   │   ├── local/            # Room database, DAOs, entities
│   │   │   │   ├── db/
│   │   │   │   ├── entities/
│   │   │   │   └── preferences/  # DataStore setup
│   │   │   └── remote/           # RSS/Atom parser, network clients
│   │   ├── playback/             # Media3 service, playback state
│   │   ├── share/                # Incoming intent handling (share, open with)
│   │   ├── ui/                   # Compose screens and components
│   │   │   ├── screens/          # Player, Subscriptions, Settings, Audiobooks
│   │   │   ├── components/       # Reusable UI components
│   │   │   ├── theme/            # Material 3 theme and colors
│   │   │   └── navigation/       # Navigation graph setup
│   │   └── util/                 # Helper utilities
│   ├── res/                      # Resources (drawable fallbacks, strings, colors)
│   └── AndroidManifest.xml
├── schemas/                      # Room migration history
└── build.gradle.kts             # Build configuration

docs/
├── android-user-scenarios.md     # Complete functional requirements map
├── android-delivery-plan.md      # Technical delivery roadmap
├── android-share-import-design.md # Share/OPML import internals
└── android-release-signing.md    # Production signing setup
```

---

## Building & Running

### Prerequisites
- Android Studio 2024.1+
- JDK 11+
- Gradle 8.0+
- Android SDK 35 (compileSdk), minSdk 26

### Build
```bash
# Debug build (applicationId: com.paab.app.test)
./gradlew assembleDebug

# Release build (applicationId: com.paab.app)
# Requires release signing credentials—see docs/android-release-signing.md
./gradlew assembleRelease

# Local release build (signed with debug keystore)
./gradlew assembleLocalRelease

# Run tests
./gradlew test              # Unit tests (JVM)
./gradlew connectedTest     # Instrumented tests (emulator/device)
```

### Installation
```bash
# Install debug build on connected device/emulator
./gradlew installDebug

# Install local release build
./gradlew installLocalRelease

# Install and run activity
./gradlew runDebug
```

---

## Verification & Testing

### Test Coverage
- **Unit Tests** (`src/test/`): RSS parser, playlist operations, Room transactions, proxy validation
- **Instrumented Tests** (`src/androidTest/`): Compose UI, real Room database, media playback, background tasks

### Verification Gate
Before submitting changes:
1. Run `./gradlew test` to verify unit tests pass
2. Run `./gradlew connectedTest` on a Pixel 9 API 35+ emulator for UI and integration tests
3. Install debug APK and manually test playback, feed refresh, offline scenarios
4. For release builds, see `.agents/rules/verification-gate.md` for detailed acceptance criteria

### Key Test Scenarios
- **Offline Playback**: Play downloaded episodes with no network connection
- **Feed Refresh**: Subscribe to a feed, manually refresh, verify new episodes persist
- **Queue Persistence**: Close and reopen app; verify queue position and active episode restored
- **Background Sync**: Trigger Smart Listening; verify episodes download automatically
- **Process Recreation**: Rotate device; verify state survives without duplicates or crashes
- **Proxy Routing**: Configure SOCKS5 proxy; verify feed fetch and playback route through proxy

---

## User Scenarios

This project follows functional user scenarios rather than individual test counts. See `docs/android-user-scenarios.md` for a detailed map of 100+ verified end-to-end scenarios, including:

- **Podcast Management**: Add RSS, import OPML, refresh feeds, unsubscribe with undo
- **Playback**: Play/pause, seek, speed control, media controls on lock screen
- **Smart Listening**: Automatic download of new episodes to local storage
- **Network Resilience**: Handle offline, proxy failures, malformed feeds gracefully
- **State Persistence**: Survive process recreation, rotation, background/restore without data loss
- **Audiobooks**: Browse local library, scan metadata, play multi-file and single-file audiobooks, gapless transitions

---

## Development Workflow

### Code Style
- Kotlin conventions with 4-space indentation
- Jetpack Compose best practices
- Null safety enforced with `@Nullable` / `@NonNull` annotations
- Comments only for non-obvious behavior

### Branching & Commits
- Branch naming: `feature/<task>`, `fix/<task>`, `chore/<task>`
- Commit messages: descriptive, referencing issue/scenario IDs where applicable
- Squash related commits before merge to main

### Version Bumping
Before pushing to main, increment `versionCode` and patch `versionName` in `app/build.gradle.kts`:
```kotlin
versionCode = 3  // +1
versionName = "2.0.1"  // patch increment
```

### Git Hooks
Pre-commit hooks validate code formatting and lint. Never bypass with `--no-verify` without explicit approval.

---

## Release Process

### Local Release
Build a production-signed APK for distribution (applicationId `com.paab.app`):
```bash
./gradlew assembleLocalRelease
```
Output: `app/build/outputs/apk/localRelease/app-localRelease.apk`

### Full Release
To build a distributable release signed with the production keystore:
1. Set environment variables:
   ```bash
   export PAAB_RELEASE_STORE_FILE=/path/to/release.keystore
   export PAAB_RELEASE_STORE_PASSWORD=...
   export PAAB_RELEASE_KEY_ALIAS=...
   export PAAB_RELEASE_KEY_PASSWORD=...
   ```
2. Run:
   ```bash
   ./gradlew assembleRelease
   ```
3. The build will validate signing configuration and produce a minified APK

See `docs/android-release-signing.md` for detailed setup.

---

## Known Limitations & Future Work

### Current Scope (MVP)
- Podcast and audiobook playback only (no editing of episodes or notes)
- Local OPML import/export (no cloud sync)
- SOCKS5 proxy only (no HTTP proxy configuration)
- No subscription management via UI beyond add/remove
- No audio effects or equalizer

### Design Decisions
- Smart Listening is fully automatic (no manual download action, no per-podcast limits, no Wi-Fi-only toggle)
- Subscription episodes must be added to playlist before playback (no direct play from subscription card outside Player)
- Downloaded audiobooks are read-only assets (never deleted or modified by the app)
- All UI state resets on cold app launch (no persistent navigation state beyond initial destination)

---

## Troubleshooting

### App Won't Connect to RSS Feeds
- Verify internet connection and DNS resolution
- Check if feed URL is valid and reachable
- If proxy is enabled, verify proxy server credentials and connectivity
- Check `Settings → Proxy → Edit` for error messages

### Playback Stutters or Drops Out
- Verify sufficient local storage for downloaded episodes
- Check device CPU/memory availability via system settings
- If using proxy, test direct connection to rule out proxy latency
- Rotate device or toggle airplane mode to reset network state

### Downloaded Episodes Missing
- Verify "Smart Listening" is enabled (automatic by default)
- Check device storage permissions via Settings
- Inspect device storage at `/data/data/com.paab.app/cache/` for audio files
- Try manual refresh via "Refresh all" in Subscriptions

### App Crashes on Startup
- Check for sufficient device storage (requires ~10 MB free)
- Try clearing app data: Settings → Apps → paab → Storage → Clear Data
- Verify Android version 8.0+ (minSdk 26)

---

## Contributing

This is an independent Android project. Issues, feature requests, and pull requests are welcome.

**Before submitting a PR:**
1. Read `.agents/rules/design-gate.md` and `.agents/rules/verification-gate.md`
2. Test locally on emulator and physical device (if applicable)
3. Run full test suite: `./gradlew test connectedTest`
4. Ensure versionCode and versionName are bumped in `build.gradle.kts`

---

## License

This project is provided as-is. See LICENSE file for details (if applicable).

---

## Resources

- **[Android Documentation](https://developer.android.com/)**: Jetpack, Compose, Media3
- **[Room Persistence](https://developer.android.com/training/data-storage/room)**: Database transactions and schema
- **[Media3 Guide](https://developer.android.com/guide/topics/media/exoplayer)**: ExoPlayer and MediaSession
- **[Material 3 Design](https://m3.material.io/)**: Design guidelines and Compose theming
- **[RSS 2.0 Spec](https://www.rssboard.org/rss-specification)**: Feed format reference

---

**Last updated**: 2026-12-09  
**Current version**: 2.0.0 (versionCode: 2)  
**Min Android**: API 26 (Android 8.0)  
**Target Android**: API 35 (Android 15)
