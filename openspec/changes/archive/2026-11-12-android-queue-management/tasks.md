# Implementation Tasks: Android Queue Management and Caching Refinements

## 1. AudioPlayer Queue Controls

- [x] 1.1 Update `AudioPlayer` interface with `playNow(track: Track)` and `playTrackClearQueue(track: Track)` methods, ensuring backward compatibility. Verify interface compiles.
- [x] 1.2 Implement `playNow(track: Track)` in `AndroidAudioPlayer` to stop current playback, remove duplicates of `track` from the remainder of the queue, insert `track` at the active head position, and begin playing it immediately. Verify with manual test or unit tests.
- [x] 1.3 Implement `playTrackClearQueue(track: Track)` in `AndroidAudioPlayer` to clear the queue and start playing only the selected track. Verify behavior.

## 2. Track Contextual Menu Refinements

- [x] 2.1 Update the track 3-dot dropdown menu in `TrackListScreen.kt` to include "Play now", "Play now & clear queue", "Play Next", "Add to Queue", and "Cache Track".
- [x] 2.2 Update "Cache Track" dropdown item enabled condition to be disabled (`enabled = false`) when `isCached == true` or `isLocalMode == true`. Verify item displays disabled when cached.

## 3. Playlist Contextual Menu & Ordering Refinements

- [x] 3.1 Update `TrackListScreen` track storage to maintain natural order from the API rather than permanently shuffling the list on load.
- [x] 3.2 Update Playlist menu options in `TrackListScreen.kt` to:
  1. "Shuffle & Replace current play-queue" (first/default option, calls `playPlaylist` with shuffled tracks)
  2. "Replace current play-queue" (calls `playPlaylist` with natural order tracks)
  3. "Shuffle & add to play-queue" (calls `addToQueue` with shuffled tracks)
  4. "add to play-queue" (calls `addToQueue` with natural order tracks)
  Verify all 4 actions invoke the appropriate player method.

## 4. Download All / Cache Icon Visibility

- [x] 4.1 Update the TopAppBar download/progress icon in `TrackListScreen.kt` to hide when all tracks in the playlist are already cached (`cachedCount == tracks.size`) and no download is active.
- [x] 4.2 Ensure that when uncached tracks remain, the icon is visible (and disabled when in Local Mode). Verify icon visibility toggling.

## 5. Verification and Validation

- [x] 5.1 Run `./gradlew compileDebugKotlin` or project build to verify Android module builds without errors.
- [x] 5.2 Validate change with `openspec validate android-queue-management`.
