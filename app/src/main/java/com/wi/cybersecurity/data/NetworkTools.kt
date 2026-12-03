package com.wi.cybersecurity.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.content.pm.PackageManager
import android.content.pm.PackageInfo
import android.content.pm.PackageManager.PackageInfoFlags
import android.content.pm.PackageManager.ApplicationInfoFlags
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.HttpURLConnection
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import java.util.Collections

data class DeviceSnapshot(
    val connected: Boolean,
    val transport: String,
    val localAddresses: List<String>,
    val dnsServers: List<String>,
    val wifiName: String?,
    val internetValidated: Boolean
)

data class DnsResult(val host: String, val addresses: List<String>, val elapsedMs: Long, val aliases: List<String>? = null)
data class PortResult(val host: String, val port: Int, val status: String, val elapsedMs: Long)
data class HostResult(val address: String, val reachable: Boolean)
data class TlsResult(
    val host: String,
    val subject: String,
    val issuer: String,
    val validFrom: String,
    val validUntil: String,
    val daysRemaining: Long,
    val protocol: String,
    val cipher: String
)
data class HeaderResult(val url: String, val statusCode: Int, val headers: Map<String, String>, val missing: List<String>)
data class AppPermissionInfo(val name: String, val packageName: String, val permissions: List<String>)

object NetworkTools {
    fun isPrivateIpv4(value: String): Boolean {
        val p = value.split(".").mapNotNull { it.toIntOrNull() }
        if (p.size != 4 || p.any { it !in 0..255 }) return false
        return p[0] == 10 ||
            (p[0] == 172 && p[1] in 16..31) ||
            (p[0] == 192 && p[1] == 168) ||
            (p[0] == 169 && p[1] == 254)
    }

    fun parsePorts(raw: String): List<Int> {
        val parts = raw.split(",", " ", ";").filter { it.isNotBlank() }
        require(parts.isNotEmpty()) { "Enter at least one port." }
        require(parts.size <= 8) { "Maximum 8 ports per scan." }
        val ports = parts.map {
            val n = it.toIntOrNull() ?: throw IllegalArgumentException("Invalid port: $it")
            require(n in 1..65535) { "Ports must be between 1 and 65535." }
            n
        }.distinct()
        require(ports.size <= 8)
        return ports
    }

    suspend fun snapshot(context: Context): DeviceSnapshot = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val props = network?.let { cm.getLinkProperties(it) }
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "VPN"
            else -> "Unknown"
        }
        val addresses = mutableListOf<String>()
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            interfaces.filter { it.isUp && !it.isLoopback }.forEach { iface ->
                Collections.list(iface.inetAddresses).filterNot { it.isLoopbackAddress }.forEach { addr ->
                    addresses += addr.hostAddress?.substringBefore("%") ?: ""
                }
            }
        } catch (_: Exception) { }
        val wifiName = try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            wifi.connectionInfo?.ssid?.takeUnless { it.isNullOrBlank() || it == "<unknown ssid>" }?.trim('"')
        } catch (_: Exception) { null }
        DeviceSnapshot(
            connected = network != null && caps != null,
            transport = transport,
            localAddresses = addresses.filter { it.isNotBlank() }.distinct(),
            dnsServers = props?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList(),
            wifiName = wifiName,
            internetValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        )
    }

    suspend fun dnsLookup(hostInput: String, context: Context? = null): DnsResult = withContext(Dispatchers.IO) {
        val host = hostInput.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
        require(host.isNotBlank() && host.length <= 253 && !host.contains(" ")) { "Enter a valid hostname." }
        val start = System.nanoTime()
        val addresses = InetAddress.getAllByName(host).map { it.hostAddress ?: "" }.filter { it.isNotBlank() }
        val elapsed = (System.nanoTime() - start) / 1_000_000
        val aliases = if (Build.VERSION.SDK_INT >= 29 && context != null) queryAliases(context, host) else null
        DnsResult(host, addresses.distinct(), elapsed, aliases)
    }

    suspend fun scanPorts(hostInput: String, rawPorts: String): List<PortResult> = withContext(Dispatchers.IO) {
        val host = hostInput.trim()
        require(isPrivateIpv4(host)) { "For safety, TCP checks are limited to private IPv4 addresses on your LAN." }
        val ports = parsePorts(rawPorts)
        ports.map { port ->
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val start = System.nanoTime()
            val status = try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 900)
                }
                "OPEN"
            } catch (_: ConnectException) {
                "CLOSED"
            } catch (_: SocketTimeoutException) {
                "FILTERED / UNKNOWN"
            } catch (_: Exception) {
                "FILTERED / UNKNOWN"
            }
            PortResult(host, port, status, (System.nanoTime() - start) / 1_000_000)
        }
    }

    suspend fun discoverLocalHosts(context: Context): List<HostResult> = withContext(Dispatchers.IO) {
        val snap = snapshot(context)
        val local = snap.localAddresses.firstOrNull { it.count { c -> c == '.' } == 3 && isPrivateIpv4(it) }
            ?: throw IllegalStateException("No private IPv4 address is available on this network.")
        val prefix = local.substringBeforeLast(".")
        val ownLast = local.substringAfterLast(".").toIntOrNull()
        val gate = Semaphore(16)
        coroutineScope {
            (1..254).filter { it != ownLast }.map { last ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        val address = "$prefix.$last"
                        val reachable = try { InetAddress.getByName(address).isReachable(350) } catch (_: Exception) { false }
                        HostResult(address, reachable)
                    }
                }
            }.awaitAll().filter { it.reachable }
        }
    }

    suspend fun inspectTls(input: String): TlsResult = withContext(Dispatchers.IO) {
        val normalized = if (input.startsWith("https://", true)) input else "https://$input"
        val url = URL(normalized)
        require(url.protocol == "https" && url.host.isNotBlank()) { "Enter an HTTPS hostname." }
        val conn = (url.openConnection() as HttpsURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = false
        }
        try {
            conn.connect() // Platform trust and hostname verification remain enabled.
            val cert = conn.serverCertificates.filterIsInstance<X509Certificate>().firstOrNull()
                ?: throw IllegalStateException("The server did not provide an X.509 certificate.")
            val days = (cert.notAfter.time - System.currentTimeMillis()) / 86_400_000
            TlsResult(
                url.host,
                cert.subjectX500Principal.name,
                cert.issuerX500Principal.name,
                cert.notBefore.toString(),
                cert.notAfter.toString(),
                days,
                "TLS (platform negotiated)",
                conn.cipherSuite ?: "Unknown"
            )
        } finally { conn.disconnect() }
    }

    suspend fun inspectHeaders(input: String): HeaderResult = withContext(Dispatchers.IO) {
        val normalized = if (input.startsWith("http://", true) || input.startsWith("https://", true)) input else "https://$input"
        val url = URL(normalized)
        require(url.protocol in listOf("http", "https") && url.host.isNotBlank()) { "Enter a valid HTTP or HTTPS URL." }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "wi-Android-Security-Inspector/1.0")
        }
        try {
            val code = conn.responseCode
            val names = listOf("Strict-Transport-Security", "Content-Security-Policy", "X-Content-Type-Options",
                "X-Frame-Options", "Referrer-Policy", "Permissions-Policy")
            val found = names.mapNotNull { key -> conn.getHeaderField(key)?.let { key to it } }.toMap()
            HeaderResult(url.toString(), code, found, names.filterNot { found.containsKey(it) })
        } finally { conn.disconnect() }
    }

    fun accessibleApps(context: Context): List<AppPermissionInfo> {
        val pm = context.packageManager
        val apps = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledApplications(ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.getInstalledApplications(0)
        }
        return apps.mapNotNull { app ->
            val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
            if (launchIntent == null || app.packageName == context.packageName) return@mapNotNull null
            val info: PackageInfo = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(app.packageName, PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                @Suppress("DEPRECATION") pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            }
            val requested = info.requestedPermissions?.toList().orEmpty()
            val sensitive = requested.filter { p ->
                p.contains("CAMERA") || p.contains("RECORD_AUDIO") || p.contains("LOCATION") ||
                    p.contains("CONTACTS") || p.contains("READ_SMS") || p.contains("READ_EXTERNAL_STORAGE") ||
                    p.contains("READ_MEDIA") || p.contains("WRITE_EXTERNAL_STORAGE")
            }
            AppPermissionInfo(pm.getApplicationLabel(app).toString(), app.packageName, sensitive.map { permission -> val granted = pm.checkPermission(permission, app.packageName) == PackageManager.PERMISSION_GRANTED; permission + if (granted) " [GRANTED]" else " [NOT GRANTED]" })
        }.sortedBy { it.name.lowercase() }
    }
}
