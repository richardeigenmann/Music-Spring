package org.richinet.musicandroid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

// Cohesive blue theme color palette
private val DeepNavyBg = Color(0xFF080E1E)
private val BlueCardSurface = Color(0xFF101C36)
private val BlueCardBorder = Color(0xFF1E3560)
private val BlueAccentBright = Color(0xFF38BDF8)
private val BlueAccentPrimary = Color(0xFF2563EB)
private val BluePillBg = Color(0xFF1D4ED8)
private val TextMutedBlue = Color(0xFF94A3B8)
private val OnlineGreen = Color(0xFF10B981)
private val OfflineRed = Color(0xFFEF4444)

data object HomeScreen : Screen {
    @Composable
    override fun Content() {
        val audioPlayer = koinInject<AudioPlayer>()
        val connectionManager = koinInject<ConnectionManager>()
        val platformActions = koinInject<PlatformActions>()
        val downloadQueueStatus = koinInject<DownloadQueueStatus>()
        val imageResolver = koinInject<ImageResolver>()
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()

        val playbackState by audioPlayer.playbackState.collectAsState()
        val queue by audioPlayer.queue.collectAsState()
        val connectionState by connectionManager.connectionState.collectAsState()
        val countdownSeconds by connectionManager.remainingCountdownSeconds.collectAsState()
        val totalDownloads by downloadQueueStatus.totalCount.collectAsState()
        val isLocalMode = connectionState == ConnectionState.LOCAL_MODE

        var showConnectionMenu by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepNavyBg,
                            Color(0xFF0B1428),
                            Color(0xFF070B16)
                        )
                    )
                )
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Span
                item(span = { GridItemSpan(2) }) {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                        Text(
                            text = "Music-Spring",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Music Dashboard & Controls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedBlue
                        )
                    }
                }

                // 1. Now Playing Hero Card (Full Width)
                item(span = { GridItemSpan(2) }) {
                    NowPlayingHeroCard(
                        playbackState = playbackState,
                        imageResolver = imageResolver,
                        onCardClick = { navigator.push(PlayerScreen) },
                        onPlayPauseClick = { audioPlayer.togglePlayPause() }
                    )
                }

                // 2. Playlist Queue Tile (with live badge)
                item {
                    DashboardTile(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        iconTint = BlueAccentBright,
                        title = "Playlist Queue",
                        subtitle = "Current tracks",
                        badge = "${queue.size} tracks",
                        onClick = { navigator.push(QueueScreen) }
                    )
                }

                // 3. Connection State Tile (Interactive with animated spinner & countdown)
                item {
                    Box {
                        ConnectionStateTile(
                            connectionState = connectionState,
                            countdownSeconds = countdownSeconds,
                            onClick = { showConnectionMenu = true }
                        )

                        DropdownMenu(
                            expanded = showConnectionMenu,
                            onDismissRequest = { showConnectionMenu = false }
                        ) {
                            if (connectionState == ConnectionState.CONNECTED) {
                                DropdownMenuItem(
                                    text = { Text("Disconnect now") },
                                    leadingIcon = { Icon(Icons.Default.CloudOff, contentDescription = null) },
                                    onClick = {
                                        showConnectionMenu = false
                                        scope.launch { connectionManager.disconnectNow() }
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Connect now") },
                                    leadingIcon = { Icon(Icons.Default.CloudDone, contentDescription = null) },
                                    onClick = {
                                        showConnectionMenu = false
                                        scope.launch { connectionManager.connectNow() }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open VPN Panel") },
                                    leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                                    onClick = {
                                        showConnectionMenu = false
                                        platformActions.openVpnSettings()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open Connection Settings") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = {
                                        showConnectionMenu = false
                                        navigator.push(SettingsScreen)
                                    }
                                )
                            }
                        }
                    }
                }

                // 4. Playlists & Tags Screen
                item {
                    DashboardTile(
                        icon = Icons.Default.LibraryMusic,
                        iconTint = Color(0xFF60A5FA),
                        title = "Playlists & Tags",
                        subtitle = "Browse music",
                        onClick = { navigator.push(TagsScreen) }
                    )
                }

                // 5. Download Manager Tile (with live badge)
                item {
                    DashboardTile(
                        icon = Icons.Default.Download,
                        iconTint = Color(0xFF818CF8),
                        title = "Downloads",
                        subtitle = "Queue manager",
                        badge = if (totalDownloads > 0) "$totalDownloads pending" else "Idle",
                        onClick = { navigator.push(getDownloadsScreen()) }
                    )
                }

                // 6. Mixing Board
                item {
                    DashboardTile(
                        icon = Icons.Default.Tune,
                        iconTint = Color(0xFFA78BFA),
                        title = "Mixing Board",
                        subtitle = "Volume faders",
                        onClick = { navigator.push(MixerScreen) }
                    )
                }

                // 7. Search Screen
                item {
                    DashboardTile(
                        icon = Icons.Default.Search,
                        iconTint = BlueAccentBright,
                        title = "Search",
                        subtitle = "Find songs & tags",
                        onClick = { navigator.push(SearchScreen) }
                    )
                }

                // 8. Download All / Sync Tile
                item {
                    DashboardTile(
                        icon = Icons.Default.CloudDownload,
                        iconTint = if (isLocalMode) TextMutedBlue else Color(0xFF38BDF8),
                        title = "Download All",
                        subtitle = if (isLocalMode) "Disabled in offline" else "Sync library",
                        enabled = !isLocalMode,
                        onClick = {
                            if (!isLocalMode) {
                                navigator.push(SyncScreen)
                            }
                        }
                    )
                }

                // 9. Check Pictures Screen
                item {
                    DashboardTile(
                        icon = Icons.Default.Image,
                        iconTint = Color(0xFF34D399),
                        title = "Check Pictures",
                        subtitle = "Artwork check",
                        onClick = { navigator.push(PictureCheckScreen) }
                    )
                }

                // 10. Settings Screen
                item(span = { GridItemSpan(2) }) {
                    DashboardTile(
                        icon = Icons.Default.Settings,
                        iconTint = Color(0xFF94A3B8),
                        title = "Settings",
                        subtitle = "Server connection, storage & app preferences",
                        onClick = { navigator.push(SettingsScreen) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingHeroCard(
    playbackState: PlaybackState,
    imageResolver: ImageResolver,
    onCardClick: () -> Unit,
    onPlayPauseClick: () -> Unit
) {
    val track = playbackState.track
    val hasTrack = track != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick)
            .border(1.dp, BlueCardBorder, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF0F2650),
                            Color(0xFF163772),
                            Color(0xFF102854)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Artwork thumbnail
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1935)),
                    contentAlignment = Alignment.Center
                ) {
                    if (track != null) {
                        AsyncImage(
                            model = imageResolver.getTrackImageSource(track),
                            contentDescription = track.trackName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = BlueAccentBright,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Track details
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (playbackState.isPlaying) Color(0xFF15803D) else BluePillBg,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = if (playbackState.isPlaying) "NOW PLAYING" else if (hasTrack) "PAUSED" else "IDLE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = track?.trackName ?: "No track currently playing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (track != null) track.getArtist() else "Tap to open player",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasTrack) {
                    IconButton(
                        onClick = onPlayPauseClick,
                        modifier = Modifier
                            .size(44.dp)
                            .background(BlueAccentPrimary, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionStateTile(
    connectionState: ConnectionState,
    countdownSeconds: Int?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(1.dp, BlueCardBorder, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = BlueCardSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                when (connectionState) {
                    ConnectionState.CONNECTED -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(OnlineGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Online",
                                tint = OnlineGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Surface(
                            color = OnlineGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = "ONLINE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnlineGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    ConnectionState.CONNECTING -> {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 3.dp,
                                color = BlueAccentBright,
                                trackColor = BlueCardBorder
                            )
                            Text(
                                text = "${countdownSeconds ?: 45}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlueAccentBright
                            )
                        }
                        Surface(
                            color = BlueAccentBright.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = "${countdownSeconds ?: 45}s",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlueAccentBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    ConnectionState.LOCAL_MODE -> {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(OfflineRed.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Offline",
                                tint = OfflineRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Surface(
                            color = OfflineRed.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = "OFFLINE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OfflineRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = "Connection",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = when (connectionState) {
                        ConnectionState.CONNECTED -> "Backend online"
                        ConnectionState.CONNECTING -> "Retrying (${countdownSeconds ?: 45}s remaining)"
                        ConnectionState.LOCAL_MODE -> "Local mode active"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .border(
                width = 1.dp,
                color = if (enabled) BlueCardBorder else BlueCardBorder.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) BlueCardSurface else BlueCardSurface.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (enabled) iconTint.copy(alpha = 0.15f) else Color.DarkGray.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (enabled) iconTint else TextMutedBlue.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (badge != null) {
                    Surface(
                        color = BluePillBg,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) TextMutedBlue else TextMutedBlue.copy(alpha = 0.4f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
