## 1. Room Database Setup
- [ ] 1.1 Add Room (`room-runtime`, `room-ktx`, `room-compiler` with KSP) dependencies to `musicandroid`.
- [ ] 1.2 Define `QueueItemEntity`, `QueueMetadataEntity`, `QueueDao` (with `Flow` queries and `@Transaction` mutation helpers), and `MusicDatabase`.
- [ ] 1.3 Provide `MusicDatabase` and `QueueDao` via Koin in `AndroidKoin.kt` and inject `QueueDao` into `AndroidAudioPlayer`.

## 2. AudioPlayer Integration
- [ ] 2.1 Replace in-memory `currentPlaylist` management in `AndroidAudioPlayer` with `QueueDao` as the source of truth, observing `Flow`s to update `_queue` and `_playbackState`.
- [ ] 2.2 Update all queue/index mutations (`playTrack`, `playNow`, `playTrackClearQueue`, `playPlaylist`, `skipNext`, `skipPrevious`, `jumpToQueueItem`, `goBackHistory`, `goForwardHistory`, `clearFutureTracks`, `addToQueue`, `playNext`, `shuffleQueue`) to write atomically to `QueueDao`.
- [ ] 2.3 Restore persisted queue state on `AndroidAudioPlayer` initialization without starting playback (`isPlaying = false`).

## 3. Verification
- [ ] 3.1 Add unit/instrumentation tests for `QueueDao` (insert, reorder/shuffle, clear future, metadata updates).
- [ ] 3.2 Build `musicandroid` and manually verify queue survives app force-stop and reopen.
