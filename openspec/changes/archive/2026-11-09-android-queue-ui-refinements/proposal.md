# Proposal: Android Queue, Tags, and Downloads Manager UI Refinements

## Why
Users need immediate visual feedback when modifying the queue (shuffle and delete future tracks). Currently, when tapping "Shuffle Queue" in the Now Playing Queue, the queue order updates internally in ExoPlayer and memory, but the UI view does not refresh to display the new shuffled track order.
Users also need cleaner queue header controls (wiring the download/progress indicator to trigger missing track downloads on single tap with a toast and open the Downloads Manager on double tap, removing redundant buttons like history left/right navigation and duplicate download icons), and a more informative Downloads Manager showing track titles and details instead of raw work IDs.
Additionally, tags/playlists (such as in `TrackListScreen`) should provide the same intuitive download button behavior: single tap downloads missing tracks for that tag/playlist showing a Toast, while double tap opens the Downloads Manager.
Furthermore, in the Downloads Manager, the next track that begins downloading must be visually consistent with the queued items shown on the screen (the next item picked to download should visibly be the next item in the on-screen queue, preventing visual divergence between memory queue and view).
Lastly, the UI previously lagged and track artwork flashed/flickers every second due to un-cached, synchronous `MediaMetadataRetriever` extraction on the Main/UI thread coupled with whole-screen recomposition on player progress ticks.

## What Changes
1. **Immediate Queue View Reactivity (Reactive `queue` StateFlow)**:
   - Expose `queue: StateFlow<List<Track>>` from `AudioPlayer` so `QueueScreen` can observe queue changes reactively via `collectAsState()`.
   - Update `queue` StateFlow immediately when `shuffleQueue()`, `clearFutureTracks()`, `addToQueue()`, `playNext()`, or `playPlaylist()` is invoked, ensuring the on-screen queue list re-renders instantly with the new order.
2. **Queue Header Streamlining & Download Gesture**:
   - Remove history left/right buttons (`goBackHistory`, `goForwardHistory`) from the queue header.
   - Wire the cache/download status progress indicator button in the queue header:
     - **Single Tap**: Trigger caching/downloading of all missing tracks in the queue and show a Toast notification (e.g., "Adding 234 tracks to download manager" or "All tracks are already downloaded").
     - **Double Tap**: Open the `DownloadsScreen`.
   - Remove the redundant separate download manager icon.
3. **Consistent Download Button Behavior on Tags (`TrackListScreen`)**:
   - Provide the same single-tap / double-tap gesture on the download button in `TrackListScreen` (tag view):
     - **Single Tap**: Enqueue missing tracks of the tag for download and display a Toast (e.g. "Adding X tracks to download manager").
     - **Double Tap**: Open the `DownloadsScreen`.
   - Add `cacheTracks(tracks: List<Track>): Int` to `AudioPlayer` so any screen can trigger batch caching with uniform feedback.
4. **Synchronized Downloads Manager Queue Display**:
   - Update `DownloadsScreen` to display track titles/filenames and download progress for active and enqueued downloads instead of raw work task IDs.
   - Ensure that the download queue structure and the displayed queued items are strictly ordered (FIFO) and synchronized with the state so that the next download initiated visibly transitions the top pending queued item into the active download state.
5. **Artwork Extraction Caching & UI Performance**:
   - Cache extracted embedded artwork in `LocalFileResolver` using an in-memory `LruCache` to eliminate redundant disk I/O and CPU-intensive ID3 tag parsing on every frame.
   - Use stable item keys in `LazyColumn(itemsIndexed(..., key = { _, track -> track.trackId }))` to prevent unnecessary re-rendering and image reloading across playback ticks.
