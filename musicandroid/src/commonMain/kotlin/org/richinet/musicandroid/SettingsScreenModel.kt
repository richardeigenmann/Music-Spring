package org.richinet.musicandroid

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsScreenModel(
    private val settingsRepository: SettingsRepository,
    private val apiService: ApiService
) : ScreenModel {
    val baseUrl: StateFlow<String> = settingsRepository.baseUrl
        .stateIn(screenModelScope, SharingStarted.WhileSubscribed(5000), "http://192.168.1.103:8011")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _diagnosticSteps = MutableStateFlow<List<DiagnosticStep>>(emptyList())
    val diagnosticSteps: StateFlow<List<DiagnosticStep>> = _diagnosticSteps.asStateFlow()

    private val _deviceNetworkInfo = MutableStateFlow<DeviceNetworkInfo?>(null)
    val deviceNetworkInfo: StateFlow<DeviceNetworkInfo?> = _deviceNetworkInfo.asStateFlow()

    fun saveBaseUrl(url: String, onSaved: () -> Unit) {
        val normalized = url.trim().trimEnd('/')
        screenModelScope.launch {
            _isSaving.value = true
            try {
                withContext(NonCancellable) {
                    settingsRepository.updateBaseUrl(normalized)
                }
                onSaved()
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun connectAndDiagnose(rawUrl: String) {
        if (_isTesting.value) return
        val normalized = rawUrl.trim().trimEnd('/')

        screenModelScope.launch {
            _isTesting.value = true
            try {
                withContext(NonCancellable) {
                    settingsRepository.updateBaseUrl(normalized)
                }

                _deviceNetworkInfo.value = PlatformNetworkDiagnostics.getDeviceNetworkInfo()

                val steps = mutableListOf(
                    DiagnosticStep("url", "URL Validation", DiagnosticStatus.RUNNING),
                    DiagnosticStep("dns", "DNS Resolution", DiagnosticStatus.PENDING),
                    DiagnosticStep("tcp", "TCP Port Reachability", DiagnosticStatus.PENDING),
                    DiagnosticStep("http", "Backend API (/api/version)", DiagnosticStatus.PENDING)
                )
                _diagnosticSteps.value = steps.toList()

                fun updateStep(id: String, status: DiagnosticStatus, detail: String) {
                    val idx = steps.indexOfFirst { it.id == id }
                    if (idx >= 0) {
                        steps[idx] = steps[idx].copy(status = status, detail = detail)
                        _diagnosticSteps.value = steps.toList()
                    }
                }

                // 1. URL Parse
                val parsedResult = parseBackendUrl(normalized)
                if (parsedResult.isFailure) {
                    updateStep(
                        "url",
                        DiagnosticStatus.FAILURE,
                        parsedResult.exceptionOrNull()?.message ?: "Invalid URL"
                    )
                    return@launch
                }
                val parsed = parsedResult.getOrThrow()
                updateStep("url", DiagnosticStatus.SUCCESS, "${parsed.scheme}://${parsed.host}:${parsed.port}")

                // 2. DNS Resolution
                updateStep("dns", DiagnosticStatus.RUNNING, "Resolving ${parsed.host}...")
                val dnsResult = PlatformNetworkDiagnostics.resolveHost(parsed.host)
                if (dnsResult.isFailure) {
                    updateStep(
                        "dns",
                        DiagnosticStatus.FAILURE,
                        dnsResult.exceptionOrNull()?.message ?: "Hostname does not resolve"
                    )
                    return@launch
                }
                val ips = dnsResult.getOrThrow()
                updateStep("dns", DiagnosticStatus.SUCCESS, ips.joinToString(", "))

                // 3. TCP Port Reachability
                updateStep("tcp", DiagnosticStatus.RUNNING, "Connecting to ${ips.first()}:${parsed.port}...")
                val tcpResult = PlatformNetworkDiagnostics.testTcpConnect(ips.first(), parsed.port)
                if (tcpResult.isFailure) {
                    updateStep(
                        "tcp",
                        DiagnosticStatus.FAILURE,
                        tcpResult.exceptionOrNull()?.message ?: "TCP connection failed"
                    )
                    return@launch
                }
                val tcpMs = tcpResult.getOrThrow()
                updateStep("tcp", DiagnosticStatus.SUCCESS, "Port ${parsed.port} open (${tcpMs} ms)")

                // 4. HTTP /api/version
                updateStep("http", DiagnosticStatus.RUNNING, "GET $normalized/api/version...")
                try {
                    val versionInfo = apiService.getVersion(normalized)
                    updateStep(
                        "http",
                        DiagnosticStatus.SUCCESS,
                        "HTTP 200 — Backend v${versionInfo.version}"
                    )
                } catch (e: Exception) {
                    val msg = e.message ?: e::class.simpleName ?: "Request failed"
                    val friendly = if (msg.contains("CLEARTEXT", ignoreCase = true)) {
                        "Cleartext HTTP blocked by Android network policy"
                    } else {
                        msg
                    }
                    updateStep("http", DiagnosticStatus.FAILURE, friendly)
                }
            } finally {
                _isTesting.value = false
            }
        }
    }
}
