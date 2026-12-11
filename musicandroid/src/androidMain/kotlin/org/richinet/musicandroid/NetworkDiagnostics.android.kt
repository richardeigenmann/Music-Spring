package org.richinet.musicandroid

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException

actual object PlatformNetworkDiagnostics : KoinComponent {
    private val context: Context by inject()

    private fun isLocalNetworkPermissionGranted(): Boolean {
        if (Build.VERSION.SDK_INT < 37) return true
        return ContextCompat.checkSelfPermission(
            context,
            "android.permission.ACCESS_LOCAL_NETWORK"
        ) == PackageManager.PERMISSION_GRANTED
    }

    actual suspend fun getDeviceNetworkInfo(): DeviceNetworkInfo = withContext(Dispatchers.IO) {
        val localNetGranted = isLocalNetworkPermissionGranted()
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null

            val transport = when {
                caps == null -> "None"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Other"
            }
            val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true

            val linkProps = if (network != null && cm != null) cm.getLinkProperties(network) else null
            val localIp = linkProps?.linkAddresses
                ?.map { it.address }
                ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                ?.hostAddress

            DeviceNetworkInfo(
                transport = transport,
                vpnActive = vpnActive,
                localIp = localIp,
                localNetworkGranted = localNetGranted
            )
        } catch (_: Exception) {
            DeviceNetworkInfo(
                transport = "Unknown",
                vpnActive = false,
                localIp = null,
                localNetworkGranted = localNetGranted
            )
        }
    }

    actual suspend fun resolveHost(host: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val addresses = NetworkBoundDns(context)
                .lookup(host)
                .mapNotNull { it.hostAddress }
                .distinct()
            if (addresses.isEmpty()) {
                Result.failure(UnknownHostException("No addresses returned for $host"))
            } else {
                Result.success(addresses)
            }
        } catch (_: UnknownHostException) {
            Result.failure(Exception("Hostname '$host' does not resolve"))
        } catch (e: Exception) {
            Result.failure(Exception("DNS error: ${e.message ?: e::class.simpleName}"))
        }
    }

    actual suspend fun testTcpConnect(host: String, port: Int, timeoutMs: Int): Result<Long> =
        withContext(Dispatchers.IO) {
            val socket = Socket()
            val start = System.currentTimeMillis()
            try {
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val elapsed = System.currentTimeMillis() - start
                Result.success(elapsed)
            } catch (_: ConnectException) {
                Result.failure(Exception("Port $port not listening (Connection refused)"))
            } catch (_: SocketTimeoutException) {
                val hint = if (!isLocalNetworkPermissionGranted()) {
                    "Android Local Network permission denied — grant it in App Settings"
                } else {
                    "firewall, VPN, or host unreachable"
                }
                Result.failure(Exception("Connection timed out after ${timeoutMs}ms ($hint)"))
            } catch (e: Exception) {
                Result.failure(Exception("TCP error: ${e.message ?: e::class.simpleName}"))
            } finally {
                try {
                    socket.close()
                } catch (_: Exception) {
                }
            }
        }
}
