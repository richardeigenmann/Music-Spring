package org.richinet.musicandroid

import org.koin.dsl.module
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.richinet.musicandroid.db.MusicDatabase
import okhttp3.Dns
import java.net.Inet4Address
import java.net.InetAddress

/**
 * DNS resolver that uses the active WiFi/local network's bound socket factory to perform
 * hostname resolution, bypassing Android's default behaviour of sending DNS queries through
 * the "default" network (which may be cellular when both WiFi and mobile data are active).
 *
 * Additionally:
 * - Falls back to appending common local search domains (fritz.box, local) for bare hostnames,
 *   since Android's Java DNS stack does not apply DHCP-provided search domains.
 * - Prefers IPv4 results to avoid Happy Eyeballs timeouts when the backend only binds IPv4.
 */
internal class NetworkBoundDns(
    private val context: Context,
    private val searchDomains: List<String> = listOf("fritz.box", "local"),
    private val preferIPv4: Boolean = true
) : Dns {

    private fun getWifiNetwork(): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        // On API 23+ we can enumerate networks and pick the WiFi one
        for (network in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return network
            }
        }
        return null
    }

    private fun resolveViaNetwork(hostname: String, network: Network?): List<InetAddress>? {
        if (network == null) return null
        return try {
            val result = network.getAllByName(hostname)?.toList()
            if (!result.isNullOrEmpty()) result else null
        } catch (_: Exception) { null }
    }

    private fun resolveWithFallback(hostname: String, network: Network?): List<InetAddress> {
        // 1. Try hostname as-is via bound network
        resolveViaNetwork(hostname, network)?.let { return it }

        // 2. Try system default for hostname as-is
        try {
            val result = Dns.SYSTEM.lookup(hostname)
            if (result.isNotEmpty()) return result
        } catch (_: Exception) {}

        // 3. For bare hostnames, try appending search domains
        if (!hostname.contains('.')) {
            for (domain in searchDomains) {
                val fqdn = "$hostname.$domain"
                resolveViaNetwork(fqdn, network)?.let {
                    println("NetworkBoundDns: resolved '$hostname' via WiFi network as '$fqdn' -> $it")
                    return it
                }
                try {
                    val result = Dns.SYSTEM.lookup(fqdn)
                    if (result.isNotEmpty()) {
                        println("NetworkBoundDns: resolved '$hostname' via system DNS as '$fqdn' -> $result")
                        return result
                    }
                } catch (_: Exception) {}
            }
        }

        // 4. Last resort – let system throw naturally
        return Dns.SYSTEM.lookup(hostname)
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val wifiNetwork = getWifiNetwork()
        val addresses = resolveWithFallback(hostname, wifiNetwork)

        return if (preferIPv4) {
            val ipv4 = addresses.filterIsInstance<Inet4Address>()
            if (ipv4.isNotEmpty()) ipv4 else addresses
        } else {
            addresses
        }
    }
}

/** Build a shared OkHttp-backed Ktor HttpClient with network-bound DNS and IPv4 preference. */
fun buildHttpClient(context: Context): HttpClient = HttpClient(OkHttp) {
    engine {
        config {
            dns(NetworkBoundDns(context))
        }
    }
}

fun createAndroidModule(context: Context) = module {
    single { buildHttpClient(context) }
    single { 
        val driver = AndroidSqliteDriver(MusicDatabase.Schema, context, "music.db")
        MusicDatabase(driver)
    }
    single<NetworkObserver> { AndroidNetworkObserver(context) }
    single { LocalFileResolver(context) }
    single { DownloadQueueManager() }
    single<DownloadQueueStatus> { get<DownloadQueueManager>() }
    single<SettingsRepository> { SettingsRepository(createDataStore(context)) }
    single<ApiService> { ApiService(get(), get()) }
    single { ConnectionManager(get(), get(), get()) }
    single<PlaylistSync> { AndroidPlaylistSync(get(), get(), get()) }
    single { QueueRepository(get()) }
    single<AudioPlayer> { AndroidAudioPlayer(get(), get(), get(), get(), get(), get()) }
    single<ImageResolver> { AndroidImageResolver(get(), get(), get()) }
    single<PictureChecker> { AndroidPictureChecker(get(), get()) }
    single<PlatformActions> { AndroidPlatformActions(context) }
}
