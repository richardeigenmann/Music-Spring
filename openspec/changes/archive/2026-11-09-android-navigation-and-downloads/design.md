# Design: Quick Navigation, Queue Management, Downloads Manager, Advanced Playlist/Track Actions, and Instant Queue Shuffle

## Architecture
- **AudioPlayer**: Expanded with `clearFutureTracks()`, `addToQueue()`, `playNext()`, and `shuffleQueue()`.
- **TopAppBar**: Home, Queue, Search, and Connection status icons.
- **QueueScreen**: Header actions for clearing future tracks, instant queue shuffle, and opening Downloads Manager.
- **DownloadsScreen**: WorkManager query of `"track_download"` tasks with individual/bulk cancellation.
- **TrackListScreen**: Header actions for playlist Replace Queue vs Add to Queue; item-level overflow menu for Play Now, Play Next, Add to Queue, and Cache.
