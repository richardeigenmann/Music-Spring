# Specifications

## Requirements
- Queue UI MUST update immediately and visually refresh upon clicking Shuffle Queue, Clear Future Tracks, Add to Queue, or Play Next:
  - `AudioPlayer` exposes a reactive `queue: StateFlow<List<Track>>`.
  - `QueueScreen` observes `queue` state so reordering or truncation triggers an instant recomposition with the updated track list.
- Queue header streamlines controls by removing history back/forward buttons, removing redundant download icons, and configuring the download indicator:
  - Single tap triggers download of missing tracks in the queue and presents a Toast message (e.g., "Adding X tracks to download manager").
  - Double tap opens the Downloads Manager screen.
- Tag screen (`TrackListScreen`) header download button provides matching behavior:
  - Single tap triggers download of missing tracks in the tag and presents a Toast message (e.g., "Adding X tracks to download manager").
  - Double tap opens the Downloads Manager screen.
- Downloads Manager displays track names and artist details for active and queued downloads alongside progress and cancellation controls.
- The Downloads Manager queue MUST visually match the download order:
  - Queued tasks are displayed in strict FIFO order matching `DownloadQueueManager`.
  - When a download begins, the task at the top of the pending list visibly transitions into the active download section, eliminating out-of-order surprises.
- Extracted local track artwork MUST be cached in memory to avoid repeated main-thread disk I/O and prevent image flashing during periodic Compose recompositions.
- Track lists in LazyColumns MUST provide stable keys to optimize Compose diffing and avoid full re-layout during state updates.
