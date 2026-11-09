# Tasks

- [x] 1. Expose `queue: StateFlow<List<Track>>` in `AudioPlayer` interface and `AndroidAudioPlayer.kt`, and observe `audioPlayer.queue.collectAsState()` in `QueueScreen.kt` to trigger immediate view refreshes on shuffle.
- [x] 2. Update `QueueScreen.kt` and `AudioPlayer`: single tap on download icon enqueues missing tracks and displays toast; double tap opens Downloads Manager.
- [x] 3. Update `TrackListScreen.kt` (tag view) download button with identical single tap (enqueue missing tracks with toast) and double tap (open Downloads Manager) behavior.
- [x] 4. Enhance `DownloadQueueManager` and `DownloadsScreen.kt` so the pending list is exposed as a reactive `StateFlow<List<DownloadTask>>` in strict FIFO order, ensuring the next task picked visually corresponds to the next item shown in the UI.
- [x] 5. Implement in-memory `LruCache` for extracted artwork in `LocalFileResolver.kt` to eliminate repeated extraction and flashing.
- [x] 6. Add stable item keys to `QueueScreen.kt` (and track list screens where applicable) to prevent unnecessary re-layout.
- [x] 7. Build and verify with Gradle.
