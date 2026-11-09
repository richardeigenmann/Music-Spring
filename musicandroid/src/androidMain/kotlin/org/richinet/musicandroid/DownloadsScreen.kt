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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow

data object DownloadsScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val workManager = remember { WorkManager.getInstance(context) }

        val workInfos by workManager.getWorkInfosByTagFlow("track_download")
            .collectAsState(initial = emptyList())

        val activeOrEnqueued = workInfos.filter {
            it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
        }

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
                        if (activeOrEnqueued.isNotEmpty()) {
                            IconButton(onClick = {
                                workManager.cancelAllWorkByTag("track_download")
                            }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Cancel All")
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            if (activeOrEnqueued.isEmpty()) {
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
                    items(activeOrEnqueued) { workInfo ->
                        val progress = workInfo.progress.getInt("progress", 0)
                        val state = workInfo.state

                        ListItem(
                            headlineContent = { Text("Download Task (${workInfo.id.toString().take(8)})") },
                            supportingContent = {
                                Column {
                                    Text("Status: $state")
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
                }
            }
        }
    }
}
