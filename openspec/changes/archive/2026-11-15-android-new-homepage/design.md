# Design: Android Themed Dashboard Homepage with Live Grid Icons

## Context
See [proposal.md](proposal.md) for background and motivation.
Currently, the Android app starts in `HomeScreen`, which renders a vertical list of tags and playlists fetched from the backend. The primary navigation is distributed across the top app bar and a navigation drawer.
To provide users with an engaging visual overview of playback and system status, the root `HomeScreen` will be converted into a dashboard grid with dynamic tiles and a cohesive blue visual theme.

## Goals / Non-Goals

**Goals:**
- Provide a responsive grid dashboard as the root screen (`HomeScreen`).
- Move the existing playlist/tag browsing list into a dedicated `TagsScreen`.
- Apply a custom modern blue theme (dark blue backgrounds, azure and sapphire cards, cyan/white accents).
- Implement live status updates on cards:
  - Play-queue card displaying the real-time track count.
  - Download Manager card displaying live queued + active task counts.
  - Connection State card displaying Online (green), Offline (red), or Connecting with a spinning circular indicator and a centered 45s countdown.
  - Current Track Details card displaying active track name, artist, and direct navigation to `PlayerScreen`.
- Implement navigation cards for all app capabilities: Tags, Search, Mixer, Settings, Check Pictures, Download All.
- Expose remaining connection attempt seconds in `ConnectionManager`.

**Non-Goals:**
- Replacing existing detailed sub-screens (`PlayerScreen`, `QueueScreen`, `DownloadsScreen`, etc.)—these screens remain the destination targets.
- Rewriting the background download logic or audio playback pipeline.

## Decisions

### 1. Screen Architecture & Navigation Separation
- **Decision**: Refactor the existing contents of `HomeScreen.kt` into a new `TagsScreen.kt`. Make `HomeScreen.kt` represent the new dashboard grid.
- **Rationale**: Voyager navigation uses `HomeScreen` as root in `App.kt`. Keeping `HomeScreen` as root means opening the app directly displays the dashboard, and `navigator.popUntilRoot()` returns to the dashboard. The Tags/Playlists screen becomes an explicit destination `TagsScreen`.
- **Alternatives Considered**: Creating `DashboardScreen` and changing Voyager root in `App.kt`. Keeping `HomeScreen` as the entrypoint is cleaner and standard in this project.

### 2. Live State Exposure for Tiles
- **AudioPlayer Queue Size**: `AudioPlayer.queue` is already a `StateFlow<List<Track>>`. The badge simply observes `queue.collectAsState().value.size`.
- **Now Playing Track**: `AudioPlayer.playbackState` provides `track: Track?` and playback state. Clicking the Now Playing card navigates directly to `PlayerScreen`.
- **Download Queue Count**: `DownloadQueueManager` is injected via Koin on Android. In commonMain, we can access download counts via `DownloadQueueManager` (or platform abstraction if necessary) or observe `activeTasks` and `queuedTasks`.
- **Connection Countdown**: In `ConnectionManager.kt`, introduce `connectionCountdown: StateFlow<Int?>`. When `verifyReachability()` starts the 45-second `withTimeoutOrNull(45000)`, a concurrent coroutine counts down from 45 to 0 at 1-second intervals. Once the check succeeds, fails, or times out, the countdown resets to `null`.

### 3. Beautiful Blue Theme Palette
- Use Material 3 dark color scheme foundation augmented with custom blue accents:
  - Background: `#0B132B` (Rich Deep Navy)
  - Card Surfaces: `#1C2541` (Midnight Slate Blue)
  - Card Outlines / Borders: `#3A506B` (Soft Steel Blue)
  - Accent / Primary Icons: `#48CAE4` / `#00B4D8` (Vibrant Cyan / Azure)
  - Badge Pills: `#0077B6` with high-contrast text `#FFFFFF`
  - Connection States: `#10B981` (Online Green), `#EF4444` (Offline Red), `#38BDF8` (Connecting Cyan)

### 4. Grid Layout Structure
- Single-column hero card at top: "Now Playing" track details card with direct tap to `PlayerScreen`.
- Two-column grid (`LazyVerticalGrid(columns = GridCells.Fixed(2))`) for all primary destinations and live tiles:
  1. Playlists & Tags (`TagsScreen`)
  2. Playlist Queue (`QueueScreen`, with live queue count badge)
  3. Connection Status (Interactive tile with live countdown spinner)
  4. Downloads (`DownloadsScreen`, with live task count badge)
  5. Search (`SearchScreen`)
  6. Mixing Board (`MixerScreen`)
  7. Check Pictures (`PictureCheckScreen`)
  8. Download All (`SyncScreen`, disabled in local mode)
  9. Settings (`SettingsScreen`)

## Risks / Trade-offs

- **[Risk] State collection overhead on Dashboard** →
  *Mitigation*: Use lightweight `StateFlow` selectors (`collectAsState()`) for queue size and connection state so only affected tiles recompose.
- **[Risk] Countdown timer drift or leakage in ConnectionManager** →
  *Mitigation*: Scope the countdown job directly within the `verifyReachability` call scope; ensuring cancellation when the reachability check completes or throws.
- **[Risk] CommonMain access to DownloadQueueManager** →
  *Mitigation*: Ensure `DownloadQueueManager` interface or Koin definition is cleanly accessible across platforms or handled safely when absent.
