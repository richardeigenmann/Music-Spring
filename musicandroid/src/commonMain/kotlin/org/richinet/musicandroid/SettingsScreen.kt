package org.richinet.musicandroid

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow

data object SettingsScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val viewModel = koinScreenModel<SettingsScreenModel>()
        val navigator = LocalNavigator.currentOrThrow
        val savedBaseUrl by viewModel.baseUrl.collectAsState()
        val isSaving by viewModel.isSaving.collectAsState()
        val isTesting by viewModel.isTesting.collectAsState()
        val diagnosticSteps by viewModel.diagnosticSteps.collectAsState()
        val deviceNetworkInfo by viewModel.deviceNetworkInfo.collectAsState()

        var baseUrlInput by remember(savedBaseUrl) { mutableStateOf(savedBaseUrl) }
        var showScanner by remember { mutableStateOf(false) }

        if (showScanner) {
            QrScanner(
                onResult = { result ->
                    baseUrlInput = result
                    showScanner = false
                },
                onDismiss = { showScanner = false }
            )
            return
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = { baseUrlInput = it },
                    label = { Text("Backend URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code")
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.saveBaseUrl(baseUrlInput) {
                                navigator.pop()
                            }
                        },
                        enabled = !isSaving && !isTesting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSaving) "Saving..." else "Save")
                    }

                    OutlinedButton(
                        onClick = { viewModel.connectAndDiagnose(baseUrlInput) },
                        enabled = !isSaving && !isTesting,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isTesting) "Testing..." else "Connect")
                    }
                }

                if (diagnosticSteps.isNotEmpty() || deviceNetworkInfo != null) {
                    DiagnosticsCard(
                        steps = diagnosticSteps,
                        networkInfo = deviceNetworkInfo
                    )
                }

                Text(
                    text = "Scan the QR code from the web app's home page or enter the URL manually (e.g., http://192.168.1.103:8011).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(
    steps: List<DiagnosticStep>,
    networkInfo: DeviceNetworkInfo?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Connection Diagnostics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            steps.forEach { step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step.status) {
                        DiagnosticStatus.PENDING -> Icon(
                            imageVector = Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Pending",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        DiagnosticStatus.RUNNING -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        DiagnosticStatus.SUCCESS -> Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "OK",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        DiagnosticStatus.FAILURE -> Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "Failed",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (step.detail.isNotEmpty()) {
                            Text(
                                text = step.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (step.status == DiagnosticStatus.FAILURE) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (networkInfo != null) {
                HorizontalDivider()
                val vpnLabel = if (networkInfo.vpnActive) "ON (may block LAN)" else "Off"
                val ipLabel = networkInfo.localIp ?: "Unknown"
                val localNetLabel = if (networkInfo.localNetworkGranted) "Granted" else "DENIED"
                val hasIssue = networkInfo.vpnActive || !networkInfo.localNetworkGranted
                Text(
                    text = "Device: ${networkInfo.transport} • IP: $ipLabel • VPN: $vpnLabel • Local Net: $localNetLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hasIssue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
