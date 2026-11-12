package org.richinet.musicandroid

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil.compose.AsyncImage
import org.koin.compose.koinInject

data object QueueScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val audioPlayer = koinInject<AudioPlayer>()
        val connectionManager = koinInject<ConnectionManager>()
        val imageResolver = koinInject<ImageResolver>()
        val playbackState by audioPlayer.playbackState.collectAsState()
        val queue by audioPlayer.queue.collectAsState()
        val isLocalMode = connectionManager.isLocalMode
        val navigator = LocalNavigator.currentOrThrow

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Queue", style = MaterialTheme.typography.titleMedium)
                            if (playbackState.playlistName.isNotBlank()) {
                                Text(playbackState.playlistName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val progress = playbackState.cacheProgress
                        val isDownloading = playbackState.isDownloading
                        val allCached = queue.isNotEmpty() && progress >= 1.0f

                        if (!allCached || isDownloading) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        enabled = !isLocalMode,
                                        onClick = {
                                            if (!isLocalMode) audioPlayer.cacheQueue()
                                        },
                                        onDoubleClick = { navigator.push(getDownloadsScreen()) }
                                    )
                            ) {
                                CircularProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = if (isLocalMode) "Caching disabled in Local Mode" else "Cache All (Tap) / Downloads Manager (Double Tap)",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isLocalMode) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }

                        IconButton(onClick = { audioPlayer.shuffleQueue() }) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Shuffle Queue")
                        }

                        IconButton(onClick = { audioPlayer.clearFutureTracks() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear Future Tracks")
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { index, track -> "${track.trackId}_$index" }
                ) { index, track ->
                    val isCurrent = track.trackId == playbackState.track?.trackId
                    ListItem(
                        headlineContent = {
                            Text(
                                track.trackName,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Unspecified
                            )
                        },
                        supportingContent = { Text(track.getArtist()) },
                        leadingContent = {
                            AsyncImage(
                                model = imageResolver.getTrackImageSource(track),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp)
                            )
                        },
                        modifier = Modifier.clickable {
                            navigator.push(TrackEditScreen(track.trackId))
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val isCached = audioPlayer.isCached(track)
                                val isCurrent = track.trackId == playbackState.track?.trackId

                                DownloadProgressButton(
                                    isCached = isCached,
                                    progress = if (isCurrent) playbackState.currentDownloadProgress else 0f,
                                    isDownloading = playbackState.isDownloading,
                                    onDownloadClick = { audioPlayer.cacheTrack(track) }
                                )

                                IconButton(onClick = { audioPlayer.jumpToQueueItem(index) }) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Play immediately",
                                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else LocalContentColor.current
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
