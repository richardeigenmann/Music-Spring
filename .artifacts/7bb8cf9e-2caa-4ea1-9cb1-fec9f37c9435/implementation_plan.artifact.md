# Implementation Plan: Quick Navigation, Queue Management, and Downloads Manager

## User Review Required

> [!IMPORTANT]
> We will add Home, Queue, and Search buttons to the `TopAppBar` in `App.kt`, an entry point to the Downloads Manager in both the Navigation Drawer and the Queue screen, "Clear Future Tracks" in the Queue screen, and a dedicated `DownloadsScreen` to view and cancel active/pending downloads.

## Open Questions
- None. All requirements and entry points have been confirmed by the user.

## Proposed Changes

### Navigation & UI
#### [MODIFY] [App.kt](file:///richi/Src/Music-Spring/musicandroid/src/commonMain/kotlin/org/richinet/musicandroid/App.kt)
- Add quick navigation action icons (`Home`, `QueueMusic`, `Search`) to the `TopAppBar`.
- Add a menu item/drawer item for "Downloads Manager" (`DownloadsScreen`).

### Queue Management
#### [MODIFY] [AudioPlayer.kt](file:///richi/Src/Music-Spring/musicandroid/src/commonMain/kotlin/org/richinet/musicandroid/AudioPlayer.kt)
- Add `clearFutureTracks()` method to `AudioPlayer` interface.

#### [MODIFY] [AndroidAudioPlayer.kt](file:///richi/Src/Music-Spring/musicandroid/src/androidMain/kotlin/org/richinet/musicandroid/AndroidAudioPlayer.kt)
- Implement `clearFutureTracks()` to truncate current playlist and ExoPlayer media items after the currently playing index.

#### [MODIFY] [QueueScreen.kt](file:///richi/Src/Music-Spring/musicandroid/src/commonMain/kotlin/org/richinet/musicandroid/QueueScreen.kt)
- Add "Clear Future Tracks" action button in the queue header.
- Add an entry point button to open `DownloadsScreen`.

### Downloads Manager
#### [NEW] [DownloadsScreen.kt](file:///richi/Src/Music-Spring/musicandroid/src/androidMain/kotlin/org/richinet/musicandroid/DownloadsScreen.kt)
- Create `DownloadsScreen` using Voyager to list active/enqueued WorkManager work items tagged with `"track_download"`.
- Provide ability to cancel individual pending/running downloads via `WorkManager.cancelWorkById()`.
- Provide ability to cancel all downloads.

## Verification Plan

### Automated Tests
- Run Gradle build (`musicandroid:app:assembleDebug`) to verify syntax and compilation.

### Manual Verification
- Deploy to device/emulator and test:
  1. TopAppBar quick navigation buttons (Home, Queue, Search).
  2. "Clear Future Tracks" in the Queue screen.
  3. Downloads Manager screen from both the Navigation Drawer and Queue screen header, testing cancellation of pending downloads.
