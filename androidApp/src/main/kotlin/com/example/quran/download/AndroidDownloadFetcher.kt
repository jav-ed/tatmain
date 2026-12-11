package com.example.quran.download

import android.net.Network
import com.example.quran.core.download.access.TestAccess
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.transfer.KtorFileFetcher
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient

/** Wi-Fi-only calls never borrow a cellular connection from the ordinary client's pool or its DNS route. */
class AndroidDownloadFetcher(private val network: AndroidDownloadNetwork, private val testAccess: TestAccess? = null) : FileFetcher {
    // Both transports carry the password of a test build the same way: to our own origin only, never across a redirect (KtorFileFetcher).
    private val authorize: suspend (String) -> String? = { url -> testAccess?.credential()?.authorizationFor(url) }
    private val ordinary = KtorFileFetcher(authorize = authorize)
    private val lock = Mutex()
    private var wifiClient: WifiClient? = null

    override suspend fun fetch(request: FetchRequest): FetchResult {
        if (!request.requiresWifi) return ordinary.fetch(request)
        return lock.withLock {
            val route = network.wifiNetwork() ?: throw WifiRequired()
            val held = wifiClient
            val bound = if (held != null && held.network == route) held else {
                held?.close()
                createWifiClient(route).also { wifiClient = it }
            }
            bound.fetcher.fetch(request)
        }
    }

    private fun createWifiClient(route: Network): WifiClient {
        val client = OkHttpClient.Builder()
            .socketFactory(route.socketFactory)
            .dns { host -> route.getAllByName(host).toList() }
            .connectionPool(ConnectionPool())
            .build()
        val fetcher = KtorFileFetcher.using(OkHttp, authorize) { engine { preconfigured = client } }
        return WifiClient(route, client, fetcher)
    }

    private class WifiClient(val network: Network, val client: OkHttpClient, val fetcher: KtorFileFetcher) {
        fun close() {
            fetcher.close()
            client.connectionPool.evictAll()
            client.dispatcher.executorService.shutdown()
        }
    }
}
