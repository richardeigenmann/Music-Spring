# Design: Queue, Tags, and Downloads Manager UI Refinements

## Architecture & Components
1. **Reactive Queue State (`queue: StateFlow<List<Track>>`)**:
   - Add `val queue: StateFlow<List<Track>>` to `AudioPlayer` interface and implement with `_queue = MutableStateFlow<List<Track>>(emptyList())` in `AndroidAudioPlayer`.
   - Update `_queue.value = currentPlaylist` whenever `currentPlaylist` is set or modified:
     - `playPlaylist()`
     - `shuffleQueue()`
     - `clearFutureTracks()`
     - `addToQueue()`
     - `playNext()`
   - In `QueueScreen.kt`, collect queue state reactively: `val queue by audioPlayer.queue.collectAsState()`, ensuring the Compose UI re-renders immediately upon shuffling.
2. **QueueScreen & TrackListScreen Header Actions**:
   - Remove history back/forward buttons from `QueueScreen`.
   - Add `cacheTracks(tracks: List<Track>): Int` to `AudioPlayer` interface and `AndroidAudioPlayer`:
     - Checks if online (shows Toast `"Cannot download while offline"` if offline).
     - Filters out tracks that are already cached via `isCached(track)`.
     - If all are cached, displays `"All tracks already downloaded"`.
     - Enqueues missing tracks to `DownloadQueueManager`, triggers workers, and shows `"Adding X tracks to download manager"`.
   - Update `QueueScreen`:
     - Single tap: `audioPlayer.cacheQueue()`.
     - Double tap: `navigator.push(getDownloadsScreen())`.
   - Update `TrackListScreen` (Tag view header download button):
     - Single tap: `audioPlayer.cacheTracks(shuffledTracks)`.
     - Double tap: `navigator.push(getDownloadsScreen())`.
3. **Synchronized DownloadsScreen & DownloadQueueManager**:
   - `DownloadQueueManager` maintains a reactive list StateFlow `queuedTasks: StateFlow<List<DownloadTask>>`. When a task is polled via `next()`, the queued list is immediately updated.
   - The UI displays:
     1. Active downloads (currently running tasks in FIFO order of inception).
     2. Pending/queued downloads in strict FIFO sequence.
   - Workers pick tasks directly from the head of this queue so the next song picked to download on the worker is visually identical to the first/next song shown under queued items on the screen.
4. **Artwork Memory Caching & Stable Recomposition**:
   - Add an `LruCache<Uri, ByteArray>` (with an appropriate size limit, e.g. 100 items or 10-20MB) in `LocalFileResolver` so `getEmbeddedPicture(uri)` does not execute disk I/O and `MediaMetadataRetriever` extraction repeatedly for the same URI.
   - Return the cached byte array so instance references remain identical for Coil, preventing re-triggering image loads.
   - Add `key = { index, track -> "${track.trackId}_$index" }` to `itemsIndexed` in `QueueScreen` (and other track lists) to ensure items are keyed stably and avoid full-list re-layout on playback ticks.
