package org.richinet.musicandroid

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.work.WorkInfo
import androidx.work.WorkManager
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import org.koin.compose.koinInject

data object DownloadsScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val workManager = remember { WorkManager.getInstance(context) }
        val queueManager = koinInject<DownloadQueueManager>()

        val workInfos by workManager.getWorkInfosByTagFlow("track_download")
            .collectAsState(initial = emptyList())
        val queuedTasks by queueManager.queuedTasks.collectAsState()
        val activeTasks by queueManager.activeTasks.collectAsState()

        val activeOrEnqueued = workInfos.filter {
            it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
        }

        val hasDownloads = activeOrEnqueued.isNotEmpty() || queuedTasks.isNotEmpty()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Downloads Manager") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (hasDownloads) {
                            IconButton(onClick = {
                                queueManager.clearAll()
                                workManager.cancelAllWorkByTag("track_download")
                            }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Cancel All")
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            if (!hasDownloads) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No active or pending downloads", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    // 1. Show active worker downloads
                    items(activeOrEnqueued) { workInfo ->
                        val progress = workInfo.progress.getInt("progress", 0)
                        val trackId = workInfo.progress.getLong("trackId", -1L)
                        val taskFromMap = if (trackId != -1L) activeTasks[trackId] else null

                        val title = workInfo.progress.getString("trackTitle")?.takeIf { it.isNotBlank() }
                            ?: taskFromMap?.trackTitle?.takeIf { it.isNotBlank() }
                            ?: workInfo.progress.getString("fileName")?.takeIf { it.isNotBlank() }
                            ?: taskFromMap?.fileName?.takeIf { it.isNotBlank() }
                            ?: "Downloading Track (${workInfo.id.toString().take(8)})"

                        val artist = workInfo.progress.getString("artist")?.takeIf { it.isNotBlank() }
                            ?: taskFromMap?.artist?.takeIf { it.isNotBlank() }

                        val state = workInfo.state

                        ListItem(
                            headlineContent = { Text(title) },
                            supportingContent = {
                                Column {
                                    if (!artist.isNullOrBlank()) {
                                        Text(artist, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text("Status: $state", style = MaterialTheme.typography.bodySmall)
                                    if (state == WorkInfo.State.RUNNING) {
                                        LinearProgressIndicator(
                                            progress = { progress / 100f },
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                        )
                                        Text("$progress%", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = {
                                    workManager.cancelWorkById(workInfo.id)
                                }) {
                                    Icon(Icons.Default.Cancel, contentDescription = "Cancel Download", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        )
                        HorizontalDivider()
                    }

                    // 2. Show queued tasks waiting for workers
                    items(queuedTasks, key = { it.trackId }) { task ->
                        ListItem(
                            headlineContent = {
                                Text(task.trackTitle.ifBlank { task.fileName })
                            },
                            supportingContent = {
                                Column {
                                    if (task.artist.isNotBlank()) {
                                        Text(task.artist, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Text("Status: Queued", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
