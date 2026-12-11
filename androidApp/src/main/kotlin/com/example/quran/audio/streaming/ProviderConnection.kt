package com.example.quran.audio.streaming

import android.net.Network
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.contact.SupportContact
import com.example.quran.download.AndroidDownloadNetwork
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.transfer.pace.RequestPace
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/** Wi-Fi-only playback uses its physical network's sockets and DNS, never an ordinary pooled cellular connection. */
internal class ProviderConnection(private val network: AndroidDownloadNetwork, private val pace: RequestPace, private val policy: () -> DownloadPolicy) {
    private val ordinary = client()
    private var wifi: Pair<Network, OkHttpClient>? = null

    class Opened(val response: Response, private val checkRoute: () -> Unit) {
        fun requireRoute() = checkRoute()
    }

    fun open(source: StreamSource, position: Long, count: Long): Opened {
        val gate = policy()
        val wifiBound = gate.state.value.wifiOnly
        val route = if (wifiBound) network.wifiNetwork() ?: throw StreamFailure("Connect to Wi-Fi, then try again.", "Wi-Fi-only playback has no verified physical Wi-Fi route") else null
        val checkRoute = {
            val latest = policy()
            if (!latest.allowsTransfer || latest.state.value.wifiOnly && !wifiBound || route != null && network.wifiNetwork() != route) {
                throw StreamFailure("Connect to Wi-Fi, then try again.", "Wi-Fi-only playback stopped because its permitted connection changed")
            }
            if (latest.state.value.network == DownloadNetwork.Offline) throw StreamFailure("Connect to the internet, then try again.", "No validated internet route for provider playback")
        }
        checkRoute()
        val client = synchronized(this) {
            if (route == null) ordinary else {
                val before = wifi
                if (before?.first == route) before.second else {
                    before?.second?.connectionPool?.evictAll()
                    client(route).also { wifi = route to it }
                }
            }
        }
        var url = source.url
        repeat(MAX_REDIRECTS + 1) { hop ->
            val request = Request.Builder().url(url).header("User-Agent", "Tatmain/1.0 (recitation playback; contact: ${SupportContact.EMAIL})")
                .header("Accept-Encoding", "identity").header("Range", "bytes=$position-${position + count - 1}").build()
            val response = ask(client, request, url, checkRoute)
            if (response.code !in REDIRECTS) return Opened(response, checkRoute)
            val next = response.header("Location")?.let { response.request.url.resolve(it) }
            response.close()
            if (hop == MAX_REDIRECTS || next == null || !StreamSource.permitted(next.toString()) || !sameProvider(source.url, next.toString())) {
                throw IOException("Refused a recording redirect outside its approved provider: source=${source.url}, destination=$next, hop=$hop")
            }
            url = next.toString()
        }
        error("Recording redirect loop escaped its fixed bound")
    }

    /**
     * Asks within the pace shared with the downloads, and waits out a server that was asked too often: a failed source stays failed until the reader's own "Try again" (ExplicitPlaybackRetry),
     * so the waiting has to happen here, while the player shows that it loads. Runs on the player's loading thread, which a stop interrupts.
     */
    private fun ask(client: OkHttpClient, request: Request, url: String, checkRoute: () -> Unit): Response {
        var tried = 0
        while (true) {
            waitFor(pace.reserve(url).inWholeMilliseconds)
            checkRoute()
            tried++
            val response = try {
                client.newCall(request).execute()
            } catch (slow: SocketTimeoutException) {
                // A timeout has already outlasted the server's count, so one more time tells whether that was it. The player cannot say meanwhile why it loads.
                if (!pace.applies(url) || tried > 1) throw slow
                continue
            }
            if (!pace.applies(url) || response.code != RequestPace.ASKED_TOO_OFTEN) return response
            response.close()
            pace.hold(url)
            if (tried == RequestPace.TRIES) throw StreamFailure("The server could not answer right now. Try again in a moment.", "Asked too often, also after $tried tries: $url")
        }
    }

    private fun waitFor(millis: Long) {
        if (millis <= 0) return
        try { Thread.sleep(millis) } catch (stopped: InterruptedException) {
            throw InterruptedIOException("The player stopped loading while a request waited its turn").apply { initCause(stopped) }
        }
    }

    private fun client(route: Network? = null): OkHttpClient {
        val builder = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool())
        if (route != null) builder.socketFactory(route.socketFactory).dns { host -> route.getAllByName(host).toList() }
        return builder.build()
    }

    private fun sameProvider(from: String, to: String): Boolean =
        (from.substringAfter("https://").substringBefore('/') == "cdn.islamic.network") ==
            (to.substringAfter("https://").substringBefore('/') == "cdn.islamic.network")

    private companion object {
        const val MAX_REDIRECTS = 4
        val REDIRECTS = setOf(301, 302, 303, 307, 308)
    }
}
