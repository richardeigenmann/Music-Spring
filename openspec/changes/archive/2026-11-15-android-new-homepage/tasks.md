## 1. Connection Countdown Support

- [x] 1.1 Add countdown timer state flow to `ConnectionManager.kt` during the 45-second reachability check and verify countdown emits seconds decrementing from 45 to 0.

## 2. Screen Refactoring & Navigation

- [x] 2.1 Extract current tag and playlist browsing list from `HomeScreen.kt` into `TagsScreen.kt` and verify compilation.
- [x] 2.2 Update navigation drawer and routes in `App.kt` to provide access to both the new `HomeScreen` (dashboard) and `TagsScreen`.

## 3. Dashboard Homepage Implementation

- [x] 3.1 Define cohesive blue theme color constants, card styling, and grid layout in `HomeScreen.kt`.
- [x] 3.2 Implement "Now Playing" track details card on the dashboard showing active track title, artist, playback status, and direct navigation to `PlayerScreen`.
- [x] 3.3 Implement interactive Connection Status tile displaying online (`CloudDone`), offline (`CloudOff`), or connecting state with spinning circular progress, central remaining seconds countdown, and connection actions menu.
- [x] 3.4 Implement live Playlist Queue tile displaying real-time queue track count and navigating to `QueueScreen`.
- [x] 3.5 Implement live Download Manager tile displaying active and pending download task counts and navigating to `DownloadsScreen`.
- [x] 3.6 Implement navigation tiles for Tags & Playlists, Search, Mixing Board, Settings, Check Pictures, and Download All (disabling when in local mode).

## 4. Verification and Build

- [x] 4.1 Build and compile the Android app module using `./gradlew :musicandroid:assembleDebug` or compile Kotlin task to verify zero syntax or typing errors.
- [x] 4.2 Validate the complete change artifacts using `openspec validate android-new-homepage`.
