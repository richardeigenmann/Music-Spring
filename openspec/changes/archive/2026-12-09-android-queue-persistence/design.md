# Design: Android Queue Persistence

## Context
`musicandroid` currently has no SQLite/Room database; `AndroidAudioPlayer` holds `currentPlaylist: MutableList<Track>`, `historyIndex: Int`, and `playlistName` in memory. Upcoming features (such as local search) will also require local relational storage, making Room/SQLite the right foundation.

## Goals / Non-Goals
- **Goals**:
  - Introduce Room (SQLite) in `musicandroid` as the single source of truth for the playback queue (`queue_items` ordered by `position`) and queue metadata (`queue_metadata`: `currentIndex`, `playlistName`).
  - Have `AndroidAudioPlayer` observe Room `Flow`s and perform queue mutations (`playTrack`, `playPlaylist`, `addToQueue`, `playNext`, `shuffleQueue`, `clearFutureTracks`, `skipNext`, `skipPrevious`, `jumpToQueueItem`, etc.) directly against the database.
  - Restore the queue and current track metadata on app startup without auto-starting playback.
- **Non-Goals**:
  - Syncing the playback queue across devices or with `musicbackend`.
  - Auto-playing audio immediately on app launch.
  - Implementing local search tables/queries in this change (handled in a follow-up change).

## Decisions
- **Storage mechanism**: **Room (SQLite)** with:
  - `QueueItemEntity`: `id` (primary key, auto-generated), `position` (Int, indexed), `trackId` (Long), and serialized/embedded `Track` fields needed by `AudioPlayer` and `QueueScreen`.
  - `QueueMetadataEntity`: singleton row (`id = 1`), `currentIndex` (Int), `playlistName` (String).
  - `QueueDao`: `@Query` returning `Flow<List<QueueItemEntity>>` ordered by `position`, `Flow<QueueMetadataEntity?>`, and `@Transaction` methods for atomic queue replacements, reordering/shuffling, and index updates.
- **Player integration**: `AndroidAudioPlayer` observes `QueueDao` flows to drive `_queue` and `_playbackState` (`hasNext`, `hasPrevious`, `track`, `playlistName`, `historyIndex`, `historySize`). `ExoPlayer` / Media3 continues to manage the active `MediaItem` and live playback state (`isPlaying`, `progress`, `duration`).
- **Startup restoration**: On initialization, `AndroidAudioPlayer` reads the current `QueueMetadataEntity` and `List<QueueItemEntity>` from Room and populates `_playbackState` with `isPlaying = false`.

## Risks / Trade-offs
- **New dependencies**: Adding Room and KSP increases build setup slightly, but establishes the local database layer needed for future offline/local search features.
- **Stale track metadata**: If a track is deleted on the server while offline, playback will fail gracefully when selected, which is already handled by `AndroidAudioPlayer`.
