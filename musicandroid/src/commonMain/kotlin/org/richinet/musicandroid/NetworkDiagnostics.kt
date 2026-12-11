package org.richinet.musicandroid

enum class DiagnosticStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILURE
}

data class DiagnosticStep(
    val id: String,
    val title: String,
    val status: DiagnosticStatus = DiagnosticStatus.PENDING,
    val detail: String = ""
)

data class DeviceNetworkInfo(
    val transport: String,
    val vpnActive: Boolean,
    val localIp: String?,
    val localNetworkGranted: Boolean = true
)

data class ParsedUrl(
    val scheme: String,
    val host: String,
    val port: Int
)

fun parseBackendUrl(rawUrl: String): Result<ParsedUrl> {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException("URL is empty"))
    }
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) {
        return Result.failure(IllegalArgumentException("Missing http:// or https:// scheme"))
    }
    val scheme = trimmed.substring(0, schemeEnd).lowercase()
    if (scheme != "http" && scheme != "https") {
        return Result.failure(IllegalArgumentException("Unsupported scheme '$scheme' (use http or https)"))
    }
    val rest = trimmed.substring(schemeEnd + 3)
    val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
    if (authority.isEmpty()) {
        return Result.failure(IllegalArgumentException("Missing hostname"))
    }

    val host: String
    val port: Int
    if (authority.startsWith("[")) {
        // IPv6 literal [::1]:8011
        val closeBracket = authority.indexOf(']')
        if (closeBracket <= 1) {
            return Result.failure(IllegalArgumentException("Invalid IPv6 host"))
        }
        host = authority.substring(1, closeBracket)
        val afterBracket = authority.substring(closeBracket + 1)
        port = if (afterBracket.startsWith(":")) {
            afterBracket.substring(1).toIntOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid port"))
        } else {
            if (scheme == "https") 443 else 80
        }
    } else {
        val colonIdx = authority.lastIndexOf(':')
        if (colonIdx > 0) {
            host = authority.substring(0, colonIdx)
            port = authority.substring(colonIdx + 1).toIntOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid port"))
        } else {
            host = authority
            port = if (scheme == "https") 443 else 80
        }
    }

    if (host.isBlank()) {
        return Result.failure(IllegalArgumentException("Missing hostname"))
    }
    if (port !in 1..65535) {
        return Result.failure(IllegalArgumentException("Port $port out of range (1-65535)"))
    }
    return Result.success(ParsedUrl(scheme, host, port))
}

expect object PlatformNetworkDiagnostics {
    suspend fun getDeviceNetworkInfo(): DeviceNetworkInfo
    suspend fun resolveHost(host: String): Result<List<String>>
    suspend fun testTcpConnect(host: String, port: Int, timeoutMs: Int = 5000): Result<Long>
}
