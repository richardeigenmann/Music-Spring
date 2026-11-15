package org.richinet.musicandroid

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var forceShowPlayer by remember { mutableStateOf(true) }
    val connectionManager = koinInject<ConnectionManager>()
    val platformActions = koinInject<PlatformActions>()
    val connectionState by connectionManager.connectionState.collectAsState()
    var showConnectionMenu by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme()
    ) {
        Navigator(HomeScreen) { navigator ->
            val isLocalMode = connectionState == ConnectionState.LOCAL_MODE
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet {
                        Spacer(Modifier.height(12.dp))
                        NavigationDrawerItem(
                            label = { Text("Home") },
                            selected = false,
                            onClick = {
                                navigator.popUntilRoot()
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Home, null) }
                        )
                        NavigationDrawerItem(
                            label = { Text("Playlists & Tags") },
                            selected = false,
                            onClick = {
                                navigator.push(TagsScreen)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) }
                        )
                        NavigationDrawerItem(
                            label = { Text("Search") },
                            selected = false,
                            onClick = {
                                navigator.push(SearchScreen)
                                scope.launch { drawerState.close() }
                            }
                        )
                        NavigationDrawerItem(
                            label = { Text("Mixing Board") },
                            selected = false,
                            onClick = {
                                navigator.push(MixerScreen)
                                scope.launch { drawerState.close() }
                            }
                        )
                        NavigationDrawerItem(
                            label = { Text("Open Player") },
                            selected = false,
                            onClick = {
                                forceShowPlayer = true
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.MusicNote, null) }
                        )
                        NavigationDrawerItem(
                            label = { Text("Settings") },
                            selected = false,
                            onClick = {
                                navigator.push(SettingsScreen)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Settings, null) }
                        )
                        NavigationDrawerItem(
                            label = { Text("Check Pictures") },
                            selected = false,
                            onClick = {
                                navigator.push(PictureCheckScreen)
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Image, null) }
                        )
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    if (isLocalMode) "Download All (Disabled in Local Mode)" else "Download All",
                                    color = if (isLocalMode) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            selected = false,
                            onClick = {
                                if (!isLocalMode) {
                                    navigator.push(SyncScreen)
                                    scope.launch { drawerState.close() }
                                }
                            },
                            icon = {
                                Icon(
                                    Icons.Default.Download,
                                    null,
                                    tint = if (isLocalMode) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else LocalContentColor.current
                                )
                            }
                        )
                        NavigationDrawerItem(
                            label = { Text("Downloads Manager") },
                            selected = false,
                            onClick = {
                                navigator.push(getDownloadsScreen())
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Download, null) }
                        )
                    }
                }
            ) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Music-Spring") },
                            navigationIcon = {
                                if (navigator.size == 1) {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                                    }
                                } else {
                                    IconButton(onClick = { navigator.pop() }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            actions = {
                                IconButton(onClick = { navigator.popUntilRoot() }) {
                                    Icon(Icons.Default.Home, contentDescription = "Home")
                                }
                                IconButton(onClick = { navigator.push(QueueScreen) }) {
                                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue")
                                }
                                IconButton(onClick = { navigator.push(SearchScreen) }) {
                                    Icon(Icons.Default.Search, contentDescription = "Search")
                                }
                                Box {
                                    IconButton(onClick = { showConnectionMenu = true }) {
                                        when (connectionState) {
                                            ConnectionState.CONNECTED -> {
                                                Icon(
                                                    imageVector = Icons.Default.CloudDone,
                                                    contentDescription = "Connected",
                                                    modifier = Modifier.size(32.dp),
                                                    tint = Color(0xFF4CAF50)
                                                )
                                            }
                                            ConnectionState.CONNECTING -> {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(28.dp),
                                                    strokeWidth = 3.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            ConnectionState.LOCAL_MODE -> {
                                                Icon(
                                                    imageVector = Icons.Default.CloudOff,
                                                    contentDescription = "Local Mode",
                                                    modifier = Modifier.size(32.dp),
                                                    tint = Color(0xFFE53935)
                                                )
                                            }
                                        }
                                    }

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
                                                    scope.launch {
                                                        connectionManager.disconnectNow()
                                                    }
                                                }
                                            )
                                        } else {
                                            DropdownMenuItem(
                                                text = { Text("Connect now") },
                                                leadingIcon = { Icon(Icons.Default.CloudDone, contentDescription = null) },
                                                onClick = {
                                                    showConnectionMenu = false
                                                    scope.launch {
                                                        connectionManager.connectNow()
                                                    }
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
                        )
                    },
                    bottomBar = {
                        NowPlayingBarWrapper(navigator, forceShowPlayer)
                    }
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        SlideTransition(navigator)
                    }
                }
            }
        }
    }
}

@Composable
fun NowPlayingBarWrapper(navigator: Navigator, forceShow: Boolean) {
    val audioPlayer = koinInject<AudioPlayer>()
    val playbackState by audioPlayer.playbackState.collectAsState()

    if (playbackState.track != null || forceShow) {
        NowPlayingBar(playbackState, audioPlayer, navigator)
    }
}

@Composable
fun NowPlayingBar(state: PlaybackState, player: AudioPlayer, navigator: Navigator) {
    val imageResolver = koinInject<ImageResolver>()

    Surface(
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    if (delta < -20) { // Swipe up
                        navigator.push(QueueScreen)
                    }
                }
            )
            .clickable { navigator.push(PlayerScreen) }
    ) {
        Column {
            LinearProgressIndicator(
                progress = { if (state.isWaitingForDownload) state.currentDownloadProgress else state.progress },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = if (state.isWaitingForDownload) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.track != null) {
                    AsyncImage(
                        model = imageResolver.getTrackImageSource(state.track),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .padding(4.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.MusicNote,
                        null,
                        modifier = Modifier.size(48.dp).padding(4.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        text = state.track?.trackName ?: "No track playing",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                    Text(
                        text = state.track?.getArtist() ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                }

                IconButton(onClick = { player.skipPrevious() }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                }

                if (state.isWaitingForDownload) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                        CircularProgressIndicator(
                            progress = { state.currentDownloadProgress },
                            modifier = Modifier.size(32.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Downloading",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                } else {
                    IconButton(onClick = { player.togglePlayPause() }) {
                        Icon(
                            if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause"
                        )
                    }
                }

                IconButton(onClick = { player.skipNext() }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                }
            }
        }
    }
}
