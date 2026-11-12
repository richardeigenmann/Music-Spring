## Purpose

Provides comprehensive queue manipulation and caching affordance controls for tracks and playlists in the Android application.

## ADDED Requirements

### Requirement: Play Now Track Action
The system SHALL provide a "Play now" action in the track contextual menu that stops current playback, removes duplicate instances of the selected track later in the play-queue, inserts the track at the head (active playback position) of the queue, and immediately starts playback.

#### Scenario: User triggers Play Now on a track
- **WHEN** the user selects "Play now" from the track options menu
- **THEN** the system SHALL stop the currently playing track, remove any duplicates of the selected track from the existing play-queue, place the selected track at the head of the play-queue, and begin playing it immediately while retaining the rest of the existing queue.

### Requirement: Play Now & Clear Queue Track Action
The system SHALL provide a "Play now & clear queue" action in the track contextual menu that clears all tracks from the play-queue and starts playback of only the selected track.

#### Scenario: User triggers Play now & clear queue on a track
- **WHEN** the user selects "Play now & clear queue" from the track options menu
- **THEN** the system SHALL clear all tracks from the existing play-queue, insert only the selected track, and start playback immediately.

### Requirement: Playlist Playback and Queue Options
The system SHALL provide options in the playlist contextual menu to replace or append tracks to the play-queue, with explicit shuffle and natural order actions.

#### Scenario: User selects Shuffle & Replace current play-queue
- **WHEN** the user opens the playlist options menu
- **THEN** "Shuffle & Replace current play-queue" SHALL be the first (default) option.
- **AND WHEN** the user selects "Shuffle & Replace current play-queue"
- **THEN** the system SHALL shuffle the playlist tracks, replace the current play-queue with the shuffled tracks, and begin playback from the start.

#### Scenario: User selects Replace current play-queue
- **WHEN** the user selects "Replace current play-queue" from the playlist options menu
- **THEN** the system SHALL replace the current play-queue with the playlist tracks in their natural received order and begin playback from the start.

#### Scenario: User selects Shuffle & add to play-queue
- **WHEN** the user selects "Shuffle & add to play-queue" from the playlist options menu
- **THEN** the system SHALL shuffle the playlist tracks and append them to the end of the current play-queue without interrupting current playback.

#### Scenario: User selects add to play-queue
- **WHEN** the user selects "add to play-queue" from the playlist options menu
- **THEN** the system SHALL append the playlist tracks in their natural received order to the end of the current play-queue without interrupting current playback.

### Requirement: Cache Track Option State
The system SHALL display the "Cache Track" option in the track contextual menu at all times, but disable it when caching is not applicable.

#### Scenario: Track is already cached
- **WHEN** a track's audio file is already cached on the device
- **THEN** the system SHALL display the "Cache Track" menu item in a disabled state.

#### Scenario: App is in Local Mode
- **WHEN** the app is in Local Mode and a track is not cached
- **THEN** the system SHALL display the "Cache Track" menu item in a disabled state.

#### Scenario: Track is not cached and app is online
- **WHEN** a track is not cached and the app is connected/online
- **THEN** the system SHALL display the "Cache Track" menu item in an enabled state.

### Requirement: Playlist Download All Icon Visibility and State
The system SHALL control the visibility and interactive state of the playlist download all / progress icon based on cache completeness and connection mode.

#### Scenario: All tracks in playlist are cached
- **WHEN** all tracks in the currently displayed playlist are already cached on the device and no downloads are in progress
- **THEN** the system SHALL hide the download all / progress icon in the TopAppBar.

#### Scenario: Some tracks are uncached while online
- **WHEN** one or more tracks in the playlist are not yet cached
- **THEN** the system SHALL show the download all icon displaying the proportion of cached tracks.

#### Scenario: Some tracks are uncached in Local Mode
- **WHEN** the app is in Local Mode and one or more tracks are not cached
- **THEN** the system SHALL show the download all icon in a disabled state.
