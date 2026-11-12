# Technical Design: Android Queue Management and Caching Refinements

## Context
See `proposal.md` and `specs/android-queue-management/spec.md` for background and behavioral requirements.
Currently, `TrackListScreen` manages a `shuffledTracks` state list populated when `tracksState` succeeds. When a user clicks "Play Now" on a track, `audioPlayer.playTrack(track)` is called, which calls `playPlaylist(listOf(track), "Single Track")`, wiping `currentPlaylist` and clearing ExoPlayer media items.
Furthermore, the playlist options menu only has "Replace Queue (Play Now)" and "Add Playlist to Queue", both using `shuffledTracks`. The download icon in the TopAppBar is always shown as long as `shuffledTracks` is not empty, even if 100% of the tracks are already cached.
In addition, `Cache Track` in the track menu was enabled if `!isLocalMode || isCached`, which meant it remained enabled when cached.

## Goals / Non-Goals

**Goals:**
- Provide true "Play now" head-insertion with duplicate elimination in `AudioPlayer` / `AndroidAudioPlayer`.
- Support "Play now & clear queue" to preserve single-track replacement behavior.
- Support 4 clear playlist queue actions:
  - "Shuffle & Replace current play-queue" (first/default)
  - "Replace current play-queue"
  - "Shuffle & add to play-queue"
  - "add to play-queue"
- Keep natural API order of tracks in `TrackListScreen` while supporting on-demand shuffling.
- Condition top bar download icon visibility on whether any track is uncached (`cachedCount < totalCount` or download in progress).
- Make "Cache Track" menu item disabled when already cached or in local mode.

**Non-Goals:**
- Changing the server-side API or tag track retrieval.
- Changing desktop or backend player queue mechanisms.
- Changing swipe-to-reorder or detailed manual queue editing in `QueueScreen`.

## Decisions

### 1. AudioPlayer Interface & AndroidAudioPlayer Queue Operations
- **Decision**:
  - Add `fun playNow(track: Track)`:
    - If `controller == null` or queue is empty: delegates to `playPlaylist(listOf(track), "Single Track")`.
    - If a queue exists and player is active:
      - Remove any duplicate of `track` located after the current track in `currentPlaylist`.
      - Stop current playback.
      - Insert `track` at the current playback index (head) in `currentPlaylist` (or replace the current playing track with this one at the head of remaining unplayed tracks).
      - Rebuild the Media3 / ExoPlayer media items (or insert media item at current index and remove current/duplicate items).
      - Set `_playbackState.value` to this track and immediately initiate playback (`startPlaybackForCurrentTrack()` or `skipToPlayable`).
  - Add `fun playTrackClearQueue(track: Track)`:
    - Explicit method replacing the queue with `listOf(track)` and starting playback (what `playTrack` historically did). Keep `playTrack` as an alias or deprecate it in favor of clear naming.
  - Extend / update playlist queue methods:
    - `playPlaylist(tracks: List<Track>, name: String)` replaces the queue and starts playback.
    - `addToQueue(tracks: List<Track>)` appends to queue.

### 2. Track Ordering in TrackListScreen
- **Decision**:
  - Maintain the raw track list received from API as `tracks: List<Track>` (natural order).
  - For display, preserve `tracks` so tracks are displayed in the expected order.
  - For "Shuffle & Replace current play-queue", pass `tracks.shuffled()` to `playPlaylist()`.
  - For "Replace current play-queue", pass `tracks` to `playPlaylist()`.
  - For "Shuffle & add to play-queue", pass `tracks.shuffled()` to `addToQueue()`.
  - For "add to play-queue", pass `tracks` to `addToQueue()`.

### 3. Track Contextual Menu & Disabled State
- **Decision**:
  - In `TrackListScreen`, update the track dropdown menu items:
    1. "Play now" -> calls `audioPlayer.playNow(track)`
    2. "Play now & clear queue" -> calls `audioPlayer.playTrackClearQueue(track)`
    3. "Play Next" -> calls `audioPlayer.playNext(track)`
    4. "Add to Queue" -> calls `audioPlayer.addToQueue(listOf(track))`
    5. "Cache Track" -> `enabled = (!isLocalMode && !isCached)`
  - Clicking a disabled menu item does nothing.

### 4. TopAppBar Download Icon Visibility
- **Decision**:
  - Check `allCached = (tracks.isNotEmpty() && cachedCount == tracks.size)`.
  - If `allCached && !isDownloading`: hide the top-bar download icon and progress indicator.
  - If `!allCached || isDownloading`: display the icon. If `isLocalMode`, keep the icon disabled.

## Risks / Trade-offs

- **[ExoPlayer / MediaController queue sync]** → When inserting at head and stopping current playback, MediaController's `currentMediaItemIndex` needs careful updating to avoid index out of bounds or race conditions.
  - *Mitigation*: Stop current playback, modify `currentPlaylist`, update media items on the controller sequentially or use `player.setMediaItems(playableTracks.map(...), currentIdx, 0L)` to cleanly switch to the new track while keeping subsequent tracks intact.
- **[Deduplication edge cases]** → User might have duplicates of the same track ID.
  - *Mitigation*: Filter out subsequent items with matching `trackId` from the remaining queue when inserting at head.
