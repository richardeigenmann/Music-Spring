# Change: Android Queue Persistence

## Why
The Android client (`musicandroid`) manages the playback queue (`currentPlaylist` / `_queue`) and playback history (`historyIndex`, `playlistName`, current track) purely in memory inside `AndroidAudioPlayer`. Every time the app process is killed or reopened on the phone, the queue is empty and the user loses their current playlist/queue and position.

Additionally, introducing a local SQLite database (Room) establishes the persistence foundation needed for upcoming offline/local features such as local search.

## What Changes
- Introduce a Room SQLite database in `musicandroid` with entities/DAOs for the playback queue (`queue_items`) and playback metadata (`queue_metadata`).
- Make the Room database the single source of truth for the playback queue, `historyIndex`, and `playlistName`, observed by `AndroidAudioPlayer`.
- Restore the persisted queue and state when `AndroidAudioPlayer` initializes, without auto-starting playback.

## Impact
- Affected specs: `android-queue-persistence` (new capability spec).
- Affected code:
  - `musicandroid/build.gradle` / `musicandroid/app/build.gradle` (Room + KSP/annotation processor dependencies)
  - `musicandroid/src/androidMain/kotlin/org/richinet/musicandroid/` (new Room database, entities, DAOs, `AndroidAudioPlayer.kt`, `AndroidKoin.kt`)
