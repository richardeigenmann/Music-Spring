# Proposal: Android App Themed Dashboard Homepage with Live Grid Icons

## Why
When the Android app opens, users currently land directly on a vertical list of tags and playlists. Navigating to other key features (current queue, download manager, mixer, player details, settings, search, sync) requires either using the navigation drawer or top app bar icon buttons. A dedicated, beautifully themed dashboard homepage with a grid of live, informative tiles will give users an immediate overview of app state (queue count, download queue, connection status with live retry countdown) and instant one-tap access to all major destinations.

## What Changes
1. **New Dashboard Homepage (`HomeScreen`)**:
   - Replace the default startup screen with a stylish, blue-themed dashboard grid.
   - Retain access to the existing tag/playlist view by extracting it to `TagsScreen` (or `PlaylistsScreen`), accessible via a prominent "Tags & Playlists" tile on the homepage grid.
2. **Themed Icon Grid**:
   - Styled with a cohesive blue theme (deep blue card backgrounds, vibrant accent icons, dark blue surfaces).
   - Responsive grid layout displaying all primary app functions.
3. **Live Status Indicators & Badges**:
   - **Current Playlist Queue Tile**: Displays the queue icon, navigates to `QueueScreen`, and shows a live badge/count of tracks currently in the queue.
   - **Connection State Tile**: Shows online (green cloud), offline (red cloud), or connecting state. When connecting during the 45-second timeout, displays a spinning progress indicator with a countdown of remaining seconds in the center. Tapping opens connection actions/menu.
   - **Download Manager Tile**: Navigates to `DownloadsScreen` and shows a live count of active and pending downloads.
   - **Now Playing / Track Details Tile**: Direct one-tap access to `PlayerScreen` (details view of current track) showing currently playing track title, artist, and playback status.
4. **App Section & Utility Tiles**:
   - **Tags & Playlists**: Navigates to the tag browsing and playback screen.
   - **Search**: Navigates to `SearchScreen`.
   - **Mixing Board**: Navigates to `MixerScreen`.
   - **Settings**: Navigates to `SettingsScreen`.
   - **Check Pictures**: Navigates to `PictureCheckScreen`.
   - **Download All**: Navigates to `SyncScreen` (with disabled indicator when offline / in local mode).
5. **Connection Countdown Tracking**:
   - Enhance `ConnectionManager` to expose remaining countdown seconds when attempting to connect during the 45-second timeout.

## Capabilities

### New Capabilities
- `android-homepage-grid`: Defines requirements for the Android homepage grid layout, blue visual theme, live dynamic tiles (queue size, downloads count, now playing track details), and quick navigation to all app sections.

### Modified Capabilities
- `android-connection-status`: Adds countdown tracking during connection verification timeout and homepage connection indicator requirements.

## Impact
- **musicandroid**:
  - `ConnectionManager.kt`: Expose active connection attempt countdown flow (45s to 0s).
  - `HomeScreen.kt`: Becomes the new dashboard homepage grid with blue theme and live cards.
  - `TagsScreen.kt`: New screen file holding the original tag/playlist browsing view.
  - `App.kt`: Update navigation, top bar, and drawer routes to accommodate the new home dashboard and tags screen.
