# Proposal: Android Queue Management and Caching Refinements

## Why
When playing tracks from tags and playlists in the Android app, user control over the play-queue is currently limited and unintuitive:
- "Play Now" on a track clears the entire existing play-queue rather than allowing the user to prioritize the track without losing their queue.
- Playlist options lack shuffle-first playback and consistent naming, forcing repetitive playback orders.
- "Cache Track" options remain clickable or hidden arbitrarily even when the track is already cached or caching is unavailable.
- The "Download All" top-bar icon acts as an unnecessary action target ("finger-trap") even when all tracks for that tag/playlist are already cached locally.

Improving queue operations, caching affordances, and playlist playback options provides predictable playback control, prevents accidental redundant downloads, and enhances the offline experience.

## What Changes
- **Track Level: "Play now" vs "Play now & clear queue"**:
  - Update "Play now" on a track to stop current playback, remove any existing duplicate instance of the track further down in the queue, insert the selected track at the head of the play-queue, and immediately begin playing it.
  - Introduce a new option "Play now & clear queue" that replaces the existing queue entirely with this single track and begins playback immediately (preserving the old "Play now" behavior).
  - Retain "Play Next" and "Add to Queue".
- **Playlist / Tag Level Playback Options**:
  - Update the playlist options menu labels and actions:
    1. "Shuffle & Replace current play-queue" (default first option: shuffles the tag/playlist tracks, replaces the active queue, and starts playback).
    2. "Replace current play-queue" (preserves natural order, replaces the active queue, and starts playback).
    3. "Shuffle & add to play-queue" (shuffles the tag/playlist tracks and appends them to the current queue).
    4. "add to play-queue" (appends tag/playlist tracks in natural order to the current queue).
- **Track Level: "Cache Track" Disabled State**:
  - Keep "Cache Track" in the 3-dot dropdown menu visible at all times, but disable it (`enabled = false`) if the track is already cached or if the app is in Local Mode.
  - In Local Mode, visually disable uncached track rows / cache icons since downloading cannot proceed.
- **Playlist Top Bar: Download All / Progress Icon Visibility**:
  - Hide the top bar download & progress icon when all tracks in the playlist are already downloaded/cached.
  - Display the icon when one or more tracks need caching or are actively downloading.
  - In Local Mode, if tracks are missing, display the icon as disabled (cannot initiate downloads).

## Capabilities

### New Capabilities
- `android-queue-management`: Defines requirements for track and playlist play-queue operations (play now with head insertion, play now & clear queue, queue deduplication, playlist shuffle and replacement options) and caching affordances (disabled cache track options, download-all icon conditional visibility).

### Modified Capabilities
- None.

## Impact
- **musicandroid**:
  - `AudioPlayer` interface and `AndroidAudioPlayer` implementation: new methods/adjustments for inserting at head and deduplicating (`playNow(track)`), and handling playlist replacement/append with optional shuffling.
  - `TrackListScreen`: dropdown menu updates for track actions and playlist actions; conditional rendering and disabled states for top-bar download button and cache menu options.
  - Potential updates to `QueueScreen` or playback controls if queue actions are referenced there.
