package org.richinet.musicandroid

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil.compose.AsyncImage
import org.koin.compose.koinInject

data class TrackListScreen(val tagId: Long, val tagName: String) : Screen {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val viewModel = koinScreenModel<TrackViewModel>()
        val playlistSync = koinInject<PlaylistSync>()
        val audioPlayer = koinInject<AudioPlayer>()
        val imageResolver = koinInject<ImageResolver>()
        val apiService = koinInject<ApiService>()
        val connectionManager = koinInject<ConnectionManager>()
        val connectionState by connectionManager.connectionState.collectAsState()
        val isLocalMode = connectionState == ConnectionState.LOCAL_MODE
        val tracksState by viewModel.tracks.collectAsState()
        val currentBaseUrl by apiService.baseUrlFlow.collectAsState()
        val navigator = LocalNavigator.currentOrThrow
        val playbackState by audioPlayer.playbackState.collectAsState()

        var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }

        val cachedFileNames = playbackState.cachedFileNames
        val cacheNonce = playbackState.cacheNonce

        val cachedCount = remember(tracks, cachedFileNames, cacheNonce) {
            tracks.count { track ->
                track.files.any { it.fileName in cachedFileNames }
            }
        }
        val progress = remember(tracks, cachedCount) {
            if (tracks.isNotEmpty()) cachedCount.toFloat() / tracks.size else 0f
        }

        LaunchedEffect(tagId, currentBaseUrl) {
            viewModel.loadTracksByTag(tagId)
        }

        LaunchedEffect(tracksState) {
            if (tracksState is UiState.Success) {
                tracks = (tracksState as UiState.Success<List<Track>>).data
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(tagName) },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (tracks.isNotEmpty()) {
                            val isDownloading = playbackState.isDownloading
                            val allCached = cachedCount == tracks.size
                            val infiniteTransition = rememberInfiniteTransition(label = "downloading")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "rotation"
                            )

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
                                                audioPlayer.cacheTracks(tracks)
                                            },
                                            onDoubleClick = {
                                                navigator.push(getDownloadsScreen())
                                            }
                                        )
                                ) {
                                    if (isDownloading) {
                                        Canvas(modifier = Modifier.size(32.dp)) {
                                            drawArc(
                                                color = Color(0xFF4CAF50),
                                                startAngle = rotation,
                                                sweepAngle = 90f,
                                                useCenter = false,
                                                style = Stroke(width = 2.dp.toPx())
                                            )
                                        }
                                    } else {
                                        CircularProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                    }
                                    Icon(
                                        Icons.Default.DownloadForOffline,
                                        contentDescription = if (isLocalMode) "Caching disabled in Local Mode" else "Cache All (Tap) / Downloads Manager (Double Tap)",
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isLocalMode) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        } else if (isDownloading) {
                                            Color(0xFF4CAF50)
                                        } else {
                                            LocalContentColor.current
                                        }
                                    )
                                }
                            }

                            var showPlaylistMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showPlaylistMenu = true }) {
                                    Icon(Icons.Default.PlaylistPlay, contentDescription = "Playlist Options")
                                }
                                DropdownMenu(
                                    expanded = showPlaylistMenu,
                                    onDismissRequest = { showPlaylistMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Shuffle & Replace current play-queue") },
                                        onClick = {
                                            showPlaylistMenu = false
                                            audioPlayer.playPlaylist(tracks.shuffled(), tagName)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Replace current play-queue") },
                                        onClick = {
                                            showPlaylistMenu = false
                                            audioPlayer.playPlaylist(tracks, tagName)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Shuffle & add to play-queue") },
                                        onClick = {
                                            showPlaylistMenu = false
                                            audioPlayer.addToQueue(tracks.shuffled())
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("add to play-queue") },
                                        onClick = {
                                            showPlaylistMenu = false
                                            audioPlayer.addToQueue(tracks)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                if (tracksState is UiState.Success || tracksState is UiState.Loading || tracksState is UiState.Error) {
                    PullToRefreshBox(
                        isRefreshing = tracksState is UiState.Loading,
                        onRefresh = { viewModel.loadTracksByTag(tagId) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (val state = tracksState) {
                            is UiState.Success -> {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    itemsIndexed(
                                        items = tracks,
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
                                            supportingContent = { Text("${track.getArtist()} - ${track.getAlbum()}") },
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
                                                    val isCached = track.files.any { it.fileName in cachedFileNames }
                                                    IconButton(
                                                        enabled = !isLocalMode && !isCached,
                                                        onClick = {
                                                            if (!isLocalMode && !isCached) audioPlayer.cacheTrack(track)
                                                        }
                                                    ) {
                                                        Icon(
                                                            if (isCached) Icons.Default.CheckCircle else Icons.Default.Download,
                                                            contentDescription = if (isCached) "Cached" else if (isLocalMode) "Download disabled in Local Mode" else "Cache",
                                                            tint = if (isCached) {
                                                                Color(0xFF4CAF50)
                                                            } else if (isLocalMode) {
                                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                            } else {
                                                                LocalContentColor.current
                                                            }
                                                        )
                                                    }
                                                    var showTrackMenu by remember { mutableStateOf(false) }
                                                    Box {
                                                        IconButton(onClick = { showTrackMenu = true }) {
                                                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                                                        }
                                                        DropdownMenu(
                                                            expanded = showTrackMenu,
                                                            onDismissRequest = { showTrackMenu = false }
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text("Play now") },
                                                                onClick = {
                                                                    showTrackMenu = false
                                                                    audioPlayer.playNow(track)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Play now & clear queue") },
                                                                onClick = {
                                                                    showTrackMenu = false
                                                                    audioPlayer.playTrackClearQueue(track)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Play Next") },
                                                                onClick = {
                                                                    showTrackMenu = false
                                                                    audioPlayer.playNext(track)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Add to Queue") },
                                                                onClick = {
                                                                    showTrackMenu = false
                                                                    audioPlayer.addToQueue(listOf(track))
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Cache Track") },
                                                                enabled = !isLocalMode && !isCached,
                                                                onClick = {
                                                                    showTrackMenu = false
                                                                    if (!isLocalMode && !isCached) audioPlayer.cacheTrack(track)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                        HorizontalDivider()
                                    }
                                }
                            }
                            is UiState.Error -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Error: ${state.message}",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            is UiState.Loading -> {
                                Box(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }
}
