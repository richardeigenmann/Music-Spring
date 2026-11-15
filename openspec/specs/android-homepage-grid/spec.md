# android-homepage-grid Specification

## Purpose
Provides a visually cohesive, blue-themed dashboard homepage grid for the Android music client, featuring live indicators for queue and download status, direct track playback control, and quick navigation to all application destinations.

## Requirements

### Requirement: Dashboard homepage grid layout and visual theme
The system SHALL display a themed grid dashboard as the default startup screen (`HomeScreen`) featuring custom blue color accents and organized action cards.

#### Scenario: Display dashboard on app launch
- **WHEN** the user opens the Android application
- **THEN** the system SHALL display the dashboard homepage grid as the top-level root screen.

#### Scenario: Visual theme styling
- **WHEN** the dashboard homepage is rendered
- **THEN** the cards and action elements SHALL use a cohesive blue theme palette (dark surface backgrounds with vibrant blue accents).

### Requirement: Playlist queue tile with live track count
The system SHALL provide a dedicated dashboard tile for the active playlist play-queue displaying the live count of queued tracks.

#### Scenario: Live queue track count displayed
- **WHEN** the user views the dashboard
- **THEN** the play-queue tile SHALL display the current number of tracks present in the playback queue.

#### Scenario: Navigate to queue screen
- **WHEN** the user taps the play-queue tile
- **THEN** the system SHALL navigate directly to the `QueueScreen`.

### Requirement: Download manager tile with live task count
The system SHALL provide a dedicated dashboard tile for the download manager displaying the live number of active and pending downloads.

#### Scenario: Live download queue count displayed
- **WHEN** the user views the dashboard
- **THEN** the download manager tile SHALL display the count of queued and running download tasks.

#### Scenario: Navigate to download manager
- **WHEN** the user taps the download manager tile
- **THEN** the system SHALL navigate to the `DownloadsScreen`.

### Requirement: Currently playing track details tile
The system SHALL provide a dashboard tile for the currently playing audio track that provides immediate visibility into playback status and one-tap access to full track details.

#### Scenario: Playback active
- **WHEN** an audio track is currently loaded or playing
- **THEN** the dashboard tile SHALL display the track title, artist name, and playback status, and tapping the tile SHALL open the full `PlayerScreen`.

#### Scenario: Playback inactive
- **WHEN** no track is currently playing or loaded
- **THEN** the tile SHALL indicate that no track is playing and prompt the user to select music or open the player.

### Requirement: Navigation tiles for core app screens
The system SHALL provide distinct grid navigation tiles for all primary application destinations.

#### Scenario: Mixing board navigation
- **WHEN** the user taps the Mixing Board tile
- **THEN** the system SHALL navigate to the `MixerScreen`.

#### Scenario: Settings navigation
- **WHEN** the user taps the Settings tile
- **THEN** the system SHALL navigate to the `SettingsScreen`.

#### Scenario: Search navigation
- **WHEN** the user taps the Search tile
- **THEN** the system SHALL navigate to the `SearchScreen`.

#### Scenario: Check pictures navigation
- **WHEN** the user taps the Check Pictures tile
- **THEN** the system SHALL navigate to the `PictureCheckScreen`.

#### Scenario: Download all sync navigation
- **WHEN** the user taps the Download All tile while online
- **THEN** the system SHALL navigate to the `SyncScreen`.

#### Scenario: Download all disabled in local mode
- **WHEN** the app is in local mode / offline
- **THEN** the Download All tile SHALL visually indicate a disabled state and prevent initiating synchronization.

### Requirement: Tags and playlists screen navigation
The system SHALL provide a dedicated dashboard tile and navigation path to browse and control playback from tags and playlists.

#### Scenario: Navigate to tags screen
- **WHEN** the user taps the Tags/Playlists tile on the dashboard
- **THEN** the system SHALL navigate to the `TagsScreen` displaying the categorized playlist and tag list.
