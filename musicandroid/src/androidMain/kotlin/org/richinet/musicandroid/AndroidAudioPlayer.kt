package org.richinet.musicandroid

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import android.widget.Toast
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.component.KoinComponent

class AndroidAudioPlayer(
    private val context: Context,
    private val apiService: ApiService,
    private val localFileResolver: LocalFileResolver,
    private val networkObserver: NetworkObserver,
    private val queueManager: DownloadQueueManager,
    private val queueRepository: QueueRepository
) : AudioPlayer, Player.Listener, KoinComponent {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val workManager = WorkManager.getInstance(context)

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    override val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val history = mutableListOf<List<Track>>()
    private var historyIndex = -1
    private var currentPlaylist = listOf<Track>()
    private var currentPlaylistName = ""
    private var restoredIndex = 0

    private var cacheUpdateJob: Job? = null
    private var persistJob: Job? = null

    init {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            controller = controllerFuture?.get()
            controller?.addListener(this)
            updateState()
        }, MoreExecutors.directExecutor())

        // Restore persisted queue on startup without auto-playing
        scope.launch(Dispatchers.IO) {
            val restored = queueRepository.loadQueue()
            if (restored != null) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    if (currentPlaylist.isEmpty()) {
                        currentPlaylist = restored.tracks
                        currentPlaylistName = restored.playlistName
                        restoredIndex = restored.currentIndex
                        _queue.value = currentPlaylist
                        _playbackState.value = _playbackState.value.copy(
                            track = currentPlaylist.getOrNull(restoredIndex),
                            isPlaying = false,
                            hasNext = restoredIndex < currentPlaylist.lastIndex,
                            hasPrevious = restoredIndex > 0,
                            playlistName = currentPlaylistName
                        )
                    }
                }
            }
        }

        // Observe Network status
        scope.launch {
            networkObserver.isOnline.collect { online ->
                val wasOffline = !_playbackState.value.isOnline
                _playbackState.value = _playbackState.value.copy(isOnline = online)

                // If we went from offline to online, refresh the player's queue
                if (online && wasOffline && _playbackState.value.isPlaying) {
                     startPlaybackForCurrentTrack()
                }

                // If we are waiting for a download and we went offline, we might need to skip
                if (!online && _playbackState.value.isWaitingForDownload) {
                    android.util.Log.d("AndroidAudioPlayer", "Went offline while waiting for download, skipping")
                    Toast.makeText(context, "Connection lost, skipping to next local track", Toast.LENGTH_SHORT).show()
                    skipNext()
                }
            }
        }

        // Observe LocalFileResolver for cache changes
        scope.launch {
            localFileResolver.foundFileNames.collect { names ->
                _playbackState.value = _playbackState.value.copy(
                    cachedFileNames = names,
                    cacheNonce = _playbackState.value.cacheNonce + 1
                )
                updateCacheProgress()

                // If we are waiting for a download and it just finished, start playing
                val currentTrack = _playbackState.value.track
                if (_playbackState.value.isWaitingForDownload && currentTrack != null && isCached(currentTrack)) {
                    android.util.Log.d("AndroidAudioPlayer", "Download completed for ${currentTrack.trackName}, starting playback")
                    _playbackState.value = _playbackState.value.copy(
                        isWaitingForDownload = false,
                        currentDownloadProgress = 0f
                    )
                    startPlaybackForCurrentTrack()
                }
            }
        }

        // Observe WorkManager for downloads and individual progress
        scope.launch {
            workManager.getWorkInfosByTagFlow("track_download").collect { workInfos ->
                val isDownloading = workInfos.any { it.state == androidx.work.WorkInfo.State.ENQUEUED || it.state == androidx.work.WorkInfo.State.RUNNING }

                // Refresh local file resolver cache if any download succeeded
                if (workInfos.any { it.state == androidx.work.WorkInfo.State.SUCCEEDED }) {
                    localFileResolver.refreshCache()
                }

                // Update progress for the current track if we're waiting for it
                val currentTrack = _playbackState.value.track
                if (_playbackState.value.isWaitingForDownload && currentTrack != null) {
                    val currentWork = workInfos.find { info ->
                        info.state == androidx.work.WorkInfo.State.RUNNING &&
                        info.progress.getLong("trackId", -1L) == currentTrack.trackId
                    }
                    if (currentWork != null) {
                        val progressValue = currentWork.progress.getInt("progress", 0) / 100f
                        _playbackState.value = _playbackState.value.copy(currentDownloadProgress = progressValue)
                    }
                }

                _playbackState.value = _playbackState.value.copy(
                    isDownloading = isDownloading
                )
            }
        }

        scope.launch {
            while (true) {
                if (_playbackState.value.isPlaying) {
                    updateProgress()
                }
                delay(1000)
            }
        }
    }

    private fun updateState() {
        val player = controller ?: return
        val currentMediaItem = player.currentMediaItem
        val trackId = currentMediaItem?.mediaId?.toLongOrNull()
        val track = currentPlaylist.find { it.trackId == trackId }

        _playbackState.value = _playbackState.value.copy(
            track = track ?: _playbackState.value.track, // Keep current track if player hasn't transitioned yet
            isPlaying = player.isPlaying,
            isLoading = player.playbackState == Player.STATE_BUFFERING,
            duration = player.duration.coerceAtLeast(0),
            hasNext = player.hasNextMediaItem(),
            hasPrevious = player.hasPreviousMediaItem(),
            playlistName = currentPlaylistName,
            historyIndex = historyIndex,
            historySize = history.size
        )
        _queue.value = currentPlaylist

        // Update cache progress asynchronously to avoid blocking Main thread
        // Cancel previous job if it exists to avoid piled up background work
        cacheUpdateJob?.cancel()
        cacheUpdateJob = scope.launch(Dispatchers.IO) {
            updateCacheProgress()
        }
        persistQueueState()
    }

    private fun persistQueueState() {
        val snapshot = currentPlaylist
        val name = currentPlaylistName
        val index = controller?.currentMediaItemIndex
            ?.takeIf { it in snapshot.indices }
            ?: restoredIndex.coerceIn(0, snapshot.lastIndex.coerceAtLeast(0))
        persistJob?.cancel()
        persistJob = scope.launch(Dispatchers.IO) {
            queueRepository.saveQueue(snapshot, index, name)
        }
    }

    private fun updateCacheProgress() {
        if (currentPlaylist.isEmpty()) {
            _playbackState.value = _playbackState.value.copy(cacheProgress = 0f)
            return
        }

        val cachedCount = currentPlaylist.count { isCached(it) }
        val progress = cachedCount.toFloat() / currentPlaylist.size.toFloat()

        _playbackState.value = _playbackState.value.copy(cacheProgress = progress)
    }

    private fun updateProgress() {
        val player = controller ?: return
        if (player.duration > 0) {
            _playbackState.value = _playbackState.value.copy(
                progress = player.currentPosition.toFloat() / player.duration.toFloat(),
                duration = player.duration
            )
        }
    }

    override fun playTrack(track: Track) {
        playNow(track)
    }

    override fun playTrackClearQueue(track: Track) {
        playPlaylist(listOf(track), "Single Track")
    }

    override fun playNow(track: Track) {
        val player = controller ?: return
        if (currentPlaylist.isEmpty()) {
            playPlaylist(listOf(track), "Single Track")
            return
        }

        val currentIndex = if (player.currentMediaItemIndex >= 0) player.currentMediaItemIndex else 0

        // Build new queue:
        // Everything up to and including currentIndex stays (or before currentIndex if player is playing),
        // but user expects: "stop the current track and insert the selected track at the head of the playing queue"
        // Also remove duplicate instances of the selected track further down the queue
        val playedTracks = currentPlaylist.take(currentIndex)
        val remainingTracks = currentPlaylist.drop(currentIndex).filter { it.trackId != track.trackId }
        currentPlaylist = playedTracks + listOf(track) + remainingTracks

        player.stop()
        skipToPlayable(currentIndex, 1)
    }

    override fun playPlaylist(tracks: List<Track>, name: String) {
        val player = controller ?: return

        // Add to history
        if (historyIndex < history.size - 1) {
            // Truncate future history if we are in the middle
            val newHistory = history.take(historyIndex + 1).toMutableList()
            newHistory.add(tracks)
            history.clear()
            history.addAll(newHistory)
        } else {
            history.add(tracks)
            if (history.size > 10) history.removeAt(0)
        }
        historyIndex = history.size - 1

        currentPlaylist = tracks
        currentPlaylistName = name

        player.stop()
        player.clearMediaItems()

        // Start with the first track
        if (tracks.isNotEmpty()) {
            skipToPlayable(0, 1)

            // Background cache next few if online
            if (_playbackState.value.isOnline) {
                tracks.drop(1).take(3).forEach { cacheTrack(it) }
            }
        }
    }

    private fun prepareForTrack(track: Track) {
        val index = currentPlaylist.indexOf(track)
        if (index != -1) {
            skipToPlayable(index, 1)
        }
    }

    private fun skipToPlayable(startIndex: Int, direction: Int) {
        val isOnline = _playbackState.value.isOnline
        var index = startIndex
        var skippedCount = 0

        while (index in currentPlaylist.indices) {
            val track = currentPlaylist[index]
            val isTrackCached = isCached(track)

            if (isTrackCached || isOnline) {
                if (skippedCount > 0 && !isOnline) {
                    Toast.makeText(context, "Skipped $skippedCount non-cached tracks", Toast.LENGTH_SHORT).show()
                }

                // Found a playable track
                _playbackState.value = _playbackState.value.copy(
                    track = track,
                    isWaitingForDownload = !isTrackCached,
                    currentDownloadProgress = 0f
                )

                if (isTrackCached) {
                    startPlaybackForCurrentTrack()
                } else {
                    cacheTrack(track)
                }
                return
            }
            index += direction
            skippedCount++
        }

        // No more playable tracks in this direction
        android.util.Log.d("AndroidAudioPlayer", "No playable tracks found in direction $direction from $startIndex")
        if (skippedCount > 0 && !isOnline) {
             Toast.makeText(context, "No more local tracks available", Toast.LENGTH_SHORT).show()
        }

        _playbackState.value = _playbackState.value.copy(
            track = null,
            isWaitingForDownload = false,
            isPlaying = false
        )
        controller?.stop()
    }

    private fun startPlaybackForCurrentTrack() {
        val player = controller ?: return
        val track = _playbackState.value.track ?: return
        val isOnline = _playbackState.value.isOnline

        // Build media items on Default dispatcher but WITHOUT blocking artwork extraction.
        // Artwork is always set as a URI (resolved lazily by the system/notification) so playback
        // starts immediately.  After playback begins we kick off a background job to load the
        // embedded picture from the file and update only the current item's metadata.
        scope.launch(Dispatchers.Default) {
            // When offline, only provide cached tracks to the player to avoid codec/retry loops
            val playableTracks = if (!isOnline) {
                currentPlaylist.filter { isCached(it) }
            } else {
                currentPlaylist
            }

            val mediaItems = playableTracks.map { t ->
                val file = t.files.firstOrNull()
                val uri = if (file != null) {
                    localFileResolver.findLocalUri(file.fileName) ?: android.net.Uri.EMPTY
                } else {
                    android.net.Uri.EMPTY
                }

                // Never block playback on embedded-picture extraction — always use the artwork URL.
                // The lazy artwork update below will swap in the embedded picture once loaded.
                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(t.trackName)
                    .setArtist(t.getArtist())
                    .setAlbumTitle(t.getAlbum())

                if (file != null) {
                    metadataBuilder.setArtworkUri(android.net.Uri.parse(apiService.getTrackImageUrl(file.fileId)))
                }

                val metadata = metadataBuilder.build()

                MediaItem.Builder()
                    .setMediaId(t.trackId.toString())
                    .setUri(uri)
                    .setMediaMetadata(metadata)
                    .build()
            }.filter { it.localConfiguration?.uri != android.net.Uri.EMPTY }

            launch(Dispatchers.Main) {
                player.setMediaItems(mediaItems)
                // Find correct index in the (potentially filtered) playableTracks list
                val startIndex = playableTracks.indexOf(track).coerceAtLeast(0)
                player.seekTo(startIndex, 0)
                player.prepare()
                player.play()
                updateState()

                // Lazily load embedded artwork for the current track only, then update its metadata
                val file = track.files.firstOrNull()
                val uri = if (file != null) localFileResolver.findLocalUri(file.fileName) else null
                if (uri != null && uri != android.net.Uri.EMPTY) {
                    scope.launch(Dispatchers.IO) {
                        val artworkData = localFileResolver.getEmbeddedPicture(uri)
                        if (artworkData != null) {
                            launch(Dispatchers.Main) {
                                val idx = player.currentMediaItemIndex
                                if (idx >= 0 && player.getMediaItemAt(idx).mediaId == track.trackId.toString()) {
                                    val updatedMetadata = player.mediaMetadata
                                        .buildUpon()
                                        .setArtworkData(artworkData, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                                        .build()
                                    player.replaceMediaItem(idx, player.getMediaItemAt(idx)
                                        .buildUpon()
                                        .setMediaMetadata(updatedMetadata)
                                        .build())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun playHistoryPlaylist(tracks: List<Track>) {
        playPlaylist(tracks, "History")
    }

    override fun isCached(track: Track): Boolean {
        val file = track.files.firstOrNull() ?: return false
        val uri = localFileResolver.findLocalUri(file.fileName)
        return uri != null
    }

    override fun cacheTrack(track: Track) {
        if (isCached(track)) {
            updateState()
            return
        }

        // Only enqueue if online
        if (_playbackState.value.isOnline) {
            queueManager.enqueue(listOf(track))
            startWork()
        }
    }

    private fun startWork() {
        val downloadRequest = OneTimeWorkRequestBuilder<DownloadWorker>()
            .addTag("track_download")
            .setInputData(Data.Builder()
                .putString("baseUrl", apiService.baseUrl)
                .build())
            .build()

        // Start 3 parallel workers
        for (i in 1..3) {
            workManager.enqueueUniqueWork(
                "downloader_$i",
                androidx.work.ExistingWorkPolicy.KEEP,
                downloadRequest
            )
        }
    }

    override fun cacheTracks(tracks: List<Track>): Int {
        if (!_playbackState.value.isOnline) {
            Toast.makeText(context, "Cannot download while offline", Toast.LENGTH_SHORT).show()
            return 0
        }
        val uncompressedTracks = tracks.filter { !isCached(it) }
        if (uncompressedTracks.isEmpty()) {
            Toast.makeText(context, "All tracks already downloaded", Toast.LENGTH_SHORT).show()
            return 0
        }

        queueManager.enqueue(uncompressedTracks)
        startWork()
        Toast.makeText(context, "Adding ${uncompressedTracks.size} tracks to download manager", Toast.LENGTH_SHORT).show()
        return uncompressedTracks.size
    }

    override fun cacheQueue(): Int {
        return cacheTracks(currentPlaylist)
    }

    override fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun seekTo(position: Long) {
        controller?.seekTo(position)
    }

    override fun skipNext() {
        val currentIndex = currentPlaylist.indexOf(_playbackState.value.track)
        if (currentIndex != -1) {
            skipToPlayable(currentIndex + 1, 1)
        }
    }

    override fun skipPrevious() {
        val currentIndex = currentPlaylist.indexOf(_playbackState.value.track)
        if (currentIndex != -1) {
            skipToPlayable(currentIndex - 1, -1)
        }
    }

    override fun jumpToQueueItem(index: Int) {
        if (index in 0 until currentPlaylist.size) {
            skipToPlayable(index, 1)
        }
    }

    override fun goBackHistory() {
        if (historyIndex > 0) {
            historyIndex--
            val tracks = history[historyIndex]
            playHistoryPlaylist(tracks)
        }
    }

    override fun goForwardHistory() {
        if (historyIndex < history.size - 1) {
            historyIndex++
            val tracks = history[historyIndex]
            playHistoryPlaylist(tracks)
        }
    }

    override fun getQueue(): List<Track> = currentPlaylist

    override fun clearFutureTracks() {
        val player = controller ?: return
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex >= 0 && currentIndex < currentPlaylist.size) {
            currentPlaylist = currentPlaylist.take(currentIndex + 1)
            if (currentIndex + 1 < player.mediaItemCount) {
                player.removeMediaItems(currentIndex + 1, player.mediaItemCount)
            }
            updateState()
        }
    }

    override fun shuffleQueue() {
        val player = controller ?: return
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex >= 0 && currentIndex < currentPlaylist.size) {
            val playedAndCurrent = currentPlaylist.take(currentIndex + 1)
            val futureTracks = currentPlaylist.drop(currentIndex + 1).shuffled()
            currentPlaylist = playedAndCurrent + futureTracks

            if (currentIndex + 1 < player.mediaItemCount) {
                player.removeMediaItems(currentIndex + 1, player.mediaItemCount)
            }
            val mediaItems = futureTracks.mapNotNull { buildMediaItem(it) }
            updateState()
            scope.launch {
                player.addMediaItems(mediaItems)
                updateState()
            }
        }
    }

    override fun addToQueue(tracks: List<Track>) {
        val player = controller ?: return
        currentPlaylist = currentPlaylist + tracks
        val mediaItems = tracks.mapNotNull { buildMediaItem(it) }
        scope.launch {
            player.addMediaItems(mediaItems)
            updateState()
        }
    }

    override fun playNext(track: Track) {
        val player = controller ?: return
        val currentIndex = if (player.currentMediaItemIndex >= 0) player.currentMediaItemIndex else 0
        currentPlaylist = currentPlaylist.toMutableList().apply {
            add(currentIndex + 1, track)
        }
        val mediaItem = buildMediaItem(track)
        if (mediaItem != null) {
            scope.launch {
                player.addMediaItem(currentIndex + 1, mediaItem)
                updateState()
            }
        }
    }

    private fun buildMediaItem(t: Track): MediaItem? {
        val file = t.files.firstOrNull()
        val uri = if (file != null) {
            localFileResolver.findLocalUri(file.fileName) ?: android.net.Uri.EMPTY
        } else {
            android.net.Uri.EMPTY
        }

        // Never block on artwork extraction — use the artwork URL so the item is built instantly.
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(t.trackName)
            .setArtist(t.getArtist())
            .setAlbumTitle(t.getAlbum())

        if (file != null) {
            metadataBuilder.setArtworkUri(android.net.Uri.parse(apiService.getTrackImageUrl(file.fileId)))
        }

        val metadata = metadataBuilder.build()

        return MediaItem.Builder()
            .setMediaId(t.trackId.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    // Player.Listener
    override fun onIsPlayingChanged(isPlaying: Boolean) {
        updateState()
    }

    override fun onPlaybackStateChanged(state: Int) {
        updateState()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val player = controller ?: return
        val currentMediaId = mediaItem?.mediaId
        val currentTrackId = _playbackState.value.track?.trackId?.toString()

        // If the player transitioned automatically (e.g. track ended), we need to check if it's cached
        if (currentMediaId != null && currentMediaId != currentTrackId) {
             val track = currentPlaylist.find { it.trackId.toString() == currentMediaId }
             if (track != null) {
                 val index = currentPlaylist.indexOf(track)
                 if (!isCached(track) && !_playbackState.value.isOnline) {
                     android.util.Log.d("AndroidAudioPlayer", "Auto-transitioned to non-cached track while offline, skipping forward")
                     skipToPlayable(index + 1, 1)
                     return
                 }

                 // If it is playable, just update the state
                 _playbackState.value = _playbackState.value.copy(
                     track = track,
                     isWaitingForDownload = !isCached(track) && _playbackState.value.isOnline
                 )
                 updateState()
             }
        } else {
            updateState()
        }

        // Lookahead caching: cache the next 3 tracks if online
        if (_playbackState.value.isOnline) {
            val currentIndex = player.currentMediaItemIndex
            if (currentIndex >= 0) {
                for (i in 1..3) {
                    val nextIndex = currentIndex + i
                    if (nextIndex < currentPlaylist.size) {
                        cacheTrack(currentPlaylist[nextIndex])
                    }
                }
            }
        }
    }
}
