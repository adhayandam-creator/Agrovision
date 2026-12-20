package com.agrovision.agro.core.network

import android.os.Build
import com.agrovision.agro.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Holds the active backend base URL.
 * Defaults to "http://10.0.2.2:8000/" on Android Emulators and "http://127.0.0.1:8000/" on
 * physical phones (`adb reverse tcp:8000 tcp:8000`), and supports parallel probing + automatic
 * Mobile Hotspot / Wi-Fi subnet peer discovery when disconnected from USB.
 */
class BaseUrlProvider {
    private val currentUrl = AtomicReference<String>(defaultBaseUrlForDevice())

    @Volatile
    private var onAutoSwitchListener: ((String) -> Unit)? = null

    fun setOnAutoSwitchListener(listener: ((String) -> Unit)?) {
        onAutoSwitchListener = listener
    }

    fun getBaseUrl(): String = currentUrl.get()

    fun setBaseUrl(newUrl: String?) {
        val normalized = normalizeUrl(newUrl) ?: defaultBaseUrlForDevice()
        currentUrl.set(normalized)
    }

    fun resolveRelativeUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val base = getBaseUrl().trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$base$cleanPath"
    }

    fun candidateBaseUrls(preferredUrl: String? = null): List<String> {
        val lanCandidates = BuildConfig.LAN_BASE_URLS
            .split(",")
            .mapNotNull { normalizeUrl(it) }
        val ordered = buildList {
            normalizeUrl(preferredUrl)?.let { add(it) }
            add(defaultBaseUrlForDevice())
            if (isRunningOnEmulator()) {
                add(BuildConfig.BASE_URL)
                add(USB_REVERSE_URL)
                add(LOCALHOST_URL)
                addAll(lanCandidates)
                add(PUBLIC_TUNNEL_URL)
            } else {
                add(USB_REVERSE_URL)
                add(LOCALHOST_URL)
                addAll(lanCandidates)
                add(PUBLIC_TUNNEL_URL)
                add(BuildConfig.BASE_URL)
            }
        }
        return ordered.distinct()
    }

    /**
     * Collects candidate peer URLs on local hotspot/Wi-Fi `/24` subnets (`swlan*`, `ap*`, `softap*`,
     * `rndis*`, `wlan*`) so a phone running Mobile Hotspot discovers the laptop's dynamic DHCP IP
     * automatically without hardcoding or rebuilding the APK.
     */
    internal fun localSubnetPeerUrls(): List<String> {
        val isJvmTest = runCatching {
            Build.FINGERPRINT.isNullOrEmpty() && Build.MODEL.isNullOrEmpty()
        }.getOrDefault(true)
        if (isJvmTest) return emptyList()

        val interfaces = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val validInterfaces = interfaces.filter { nif ->
            val name = nif.name.orEmpty().lowercase()
            runCatching { nif.isUp && !nif.isLoopback && !nif.isVirtual }.getOrDefault(false) &&
                (name.startsWith("swlan") ||
                    name.startsWith("ap") ||
                    name.startsWith("softap") ||
                    name.startsWith("rndis") ||
                    name.startsWith("wlan") ||
                    name.startsWith("eth"))
        }.sortedBy { nif ->
            val name = nif.name.orEmpty().lowercase()
            when {
                name.startsWith("swlan") || name.startsWith("ap") || name.startsWith("softap") -> 0
                name.startsWith("rndis") -> 1
                name.startsWith("wlan1") || name.startsWith("wlan2") -> 2
                else -> 3
            }
        }

        val peers = LinkedHashSet<String>()
        for (nif in validInterfaces) {
            val addresses = runCatching { nif.inetAddresses.toList() }.getOrDefault(emptyList())
            for (addr in addresses) {
                if (addr !is Inet4Address || !addr.isSiteLocalAddress) continue
                val ip = addr.hostAddress ?: continue
                val parts = ip.split(".")
                if (parts.size != 4) continue
                val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
                val selfHost = parts[3].toIntOrNull() ?: continue
                for (host in 2..254) {
                    if (host != selfHost) {
                        peers.add("http://$prefix.$host:8000/")
                    }
                }
                if (selfHost != 1) {
                    peers.add("http://$prefix.1:8000/")
                }
            }
        }
        return peers.toList()
    }

    /**
     * Probes known candidate `/api/health` endpoints in parallel, then falls back to racing active
     * Mobile Hotspot / Wi-Fi `/24` subnet peers if none of the known endpoints responded.
     */
    suspend fun autoResolveHealthyUrl(preferredUrl: String? = null): String? = withContext(Dispatchers.IO) {
        val candidates = candidateBaseUrls(preferredUrl)
        val probeClient = OkHttpClient.Builder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(2000, TimeUnit.MILLISECONDS)
            .build()

        val results = coroutineScope {
            candidates.mapIndexed { idx, candidate ->
                async {
                    if (probeHealth(probeClient, candidate)) idx to candidate else null
                }
            }.awaitAll()
        }

        val primaryWinner = results.filterNotNull().minByOrNull { it.first }?.second
        val winner = primaryWinner ?: run {
            val seen = candidates.toHashSet()
            val subnetPeers = localSubnetPeerUrls().filterNot { it in seen }
            raceFirstHealthyUrl(
                urls = subnetPeers,
                connectTimeoutMs = 450,
                readTimeoutMs = 800,
            )
        }

        if (winner != null && winner != getBaseUrl()) {
            setBaseUrl(winner)
            onAutoSwitchListener?.invoke(winner)
        }
        winner
    }

    private suspend fun raceFirstHealthyUrl(
        urls: List<String>,
        connectTimeoutMs: Long,
        readTimeoutMs: Long,
    ): String? = coroutineScope {
        if (urls.isEmpty()) return@coroutineScope null
        val probeClient = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
        val semaphore = Semaphore(64)
        val found = CompletableDeferred<String?>()

        val jobs = urls.map { candidate ->
            launch(Dispatchers.IO) {
                semaphore.withPermit {
                    if (found.isCompleted) return@withPermit
                    if (probeHealth(probeClient, candidate)) {
                        found.complete(candidate)
                    }
                }
            }
        }
        launch {
            jobs.joinAll()
            if (!found.isCompleted) found.complete(null)
        }

        try {
            found.await()
        } finally {
            jobs.forEach { it.cancel() }
        }
    }

    private suspend fun probeHealth(client: OkHttpClient, candidate: String): Boolean =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(
                Request.Builder().url("${candidate.trimEnd('/')}/api/health").get().build(),
            )
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resume(false)
                }

                override fun onResponse(call: Call, response: Response) {
                    val ok = runCatching {
                        response.use { resp ->
                            resp.isSuccessful && (resp.body?.string()?.contains("AGROVISION") == true)
                        }
                    }.getOrDefault(false)
                    if (cont.isActive) cont.resume(ok)
                }
            })
        }

    fun dynamicBaseUrlInterceptor(): Interceptor = Interceptor { chain ->
        val original = chain.request()
        val updatedRequest = rewriteRequestTo(original, currentUrl.get())
        try {
            chain.proceed(updatedRequest)
        } catch (ioEx: IOException) {
            val isSse = original.url.encodedPath.contains("notifications/stream") ||
                original.header("Accept")?.contains("text/event-stream") == true
            val isOneShotBody = original.body?.isOneShot() == true
            if (isSse || isOneShotBody) {
                throw ioEx
            }

            val failedBase = updatedRequest.url.newBuilder()
                .encodedPath("/")
                .query(null)
                .fragment(null)
                .build()
            val recovered = runBlocking(Dispatchers.IO) {
                autoResolveHealthyUrl(preferredUrl = null)
            }
            val recoveredUrl = recovered?.toHttpUrlOrNull()
            if (recovered != null && recoveredUrl != null && recoveredUrl != failedBase) {
                val retriedRequest = rewriteRequestTo(original, recovered)
                chain.proceed(retriedRequest)
            } else {
                throw ioEx
            }
        }
    }

    private fun rewriteRequestTo(original: Request, targetBaseUrl: String): Request {
        val defaultHttpUrl: HttpUrl? = BuildConfig.BASE_URL.toHttpUrlOrNull()
        val activeHttpUrl: HttpUrl? = targetBaseUrl.toHttpUrlOrNull()
        return if (
            defaultHttpUrl != null &&
            activeHttpUrl != null &&
            original.url.host == defaultHttpUrl.host &&
            original.url.port == defaultHttpUrl.port
        ) {
            val rebuiltUrl = original.url.newBuilder()
                .scheme(activeHttpUrl.scheme)
                .host(activeHttpUrl.host)
                .port(activeHttpUrl.port)
                .build()
            original.newBuilder().url(rebuiltUrl).build()
        } else {
            original
        }
    }

    companion object {
        const val USB_REVERSE_URL = "http://127.0.0.1:8000/"
        const val LOCALHOST_URL = "http://localhost:8000/"
        const val PUBLIC_TUNNEL_URL = "https://laptop-idq4639e.tail356370.ts.net/"

        private inline fun safeLower(getter: () -> String?): String =
            runCatching { getter()?.lowercase().orEmpty() }.getOrDefault("")

        fun isRunningOnEmulator(): Boolean {
            val fp = safeLower { Build.FINGERPRINT }
            val model = safeLower { Build.MODEL }
            val hardware = safeLower { Build.HARDWARE }
            val manufacturer = safeLower { Build.MANUFACTURER }
            val product = safeLower { Build.PRODUCT }
            if (fp.isEmpty() && model.isEmpty() && hardware.isEmpty()) return false
            return fp.startsWith("generic") ||
                fp.startsWith("unknown") ||
                fp.contains("emulator") ||
                model.contains("google_sdk") ||
                model.contains("emulator") ||
                model.contains("android sdk built for") ||
                manufacturer.contains("genymotion") ||
                hardware.contains("goldfish") ||
                hardware.contains("ranchu") ||
                product.contains("sdk") ||
                product.contains("emulator") ||
                product.contains("simulator")
        }

        fun defaultBaseUrlForDevice(): String =
            if (isRunningOnEmulator()) BuildConfig.BASE_URL else USB_REVERSE_URL

        fun normalizeUrl(raw: String?): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
