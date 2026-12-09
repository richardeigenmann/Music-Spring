# queue-persistence Specification

## Purpose
TBD - created by archiving change android-queue-persistence. Update Purpose after archive.

## Requirements

### Requirement: Persist Playback Queue State
The Android client SHALL persist the current playback queue, current track index, and playlist name to local storage whenever the queue or current position changes.

#### Scenario: Queue is modified
- **WHEN** the user plays a track, plays a playlist, adds tracks to the queue, plays a track next, shuffles the queue, clears future tracks, or skips to another track
- **THEN** the updated queue, current index, and playlist name are persisted asynchronously to local storage

### Requirement: Restore Playback Queue on Startup
The Android client SHALL restore the persisted playback queue, current track index, and playlist name when the app starts.

#### Scenario: App restarts with a non-empty persisted queue
- **WHEN** the app is launched and a non-empty queue was previously persisted
- **THEN** the queue, current track, `hasNext`/`hasPrevious` flags, and playlist name are restored in `AudioPlayer`
- **AND** playback remains paused (`isPlaying = false`) until the user initiates playback

#### Scenario: App restarts with no persisted queue
- **WHEN** the app is launched and no queue was previously persisted (or the persisted data is empty/corrupt)
- **THEN** the queue initializes as empty without crashing
