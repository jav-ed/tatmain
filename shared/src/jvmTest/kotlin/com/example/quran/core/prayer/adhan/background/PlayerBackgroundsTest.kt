package com.example.quran.core.prayer.adhan.background

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.DownloadSettingsStore
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.prayer.adhan.look.AdhanLookStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayerBackgroundsTest {
    @Test
    fun firstUseRespectsWifiAndDownloadsOnlyAqsaAndKeepsRemovalAcrossRestart() = runBlocking {
        val root = newTestRoot()
        val job = SupervisorJob()
        val scope = CoroutineScope(coroutineContext + job)
        try {
            val preferences = PreferenceDataStoreFactory.create(scope = scope) { (root / "app.preferences_pb").toFile() }
            val route = MutableStateFlow(DownloadNetwork.Other)
            val policy = DownloadPolicy(DownloadSettingsStore(preferences), route, scope)
            policy.load()
            policy.chooseWifiOnly(true)
            val list = BackgroundCatalogue.BASE + "manifest.json"
            val aqsa = BackgroundCatalogue.parse(pictureList).first()
            assertEquals("background:aqsa", aqsa.id)
            val served = aqsa.files.associate { it.url to hostedArt.resolve(it.url.substringAfterLast('/')).readBytes() }.toMutableMap()
            served[list] = pictureList.encodeToByteArray()
            val network = FakeFetcher(FileSystem.SYSTEM, served)
            val transport = PolicyFileFetcher(network, policy)
            val store = DownloadStore(root)
            val look = AdhanLookStore(preferences)
            suspend fun restart(): DownloadCenter {
                val art = PlayerBackgrounds(store, transport, look, scope)
                return DownloadCenter(art.restore(), PackInstaller(transport, store), store, scope,
                    policy = policy, backgrounds = art)
            }
            val center = restart()
            val art = checkNotNull(center.backgrounds)
            assertTrue(network.requests.isEmpty())
            art.open(center)
            assertTrue(network.requests.isEmpty())
            route.value = DownloadNetwork.Wifi
            withTimeout(10000) {
                policy.state.first { it.allowsTransfer }
                art.open(center)
                center.states.first { it[aqsa.id] == PackState.Ready }
            }
            assertEquals(listOf(list) + aqsa.files.map { it.url }, network.requests.map { it.url })
            assertEquals(aqsa.id, look.playerBackground())
            val before = look.load()
            art.choose(PlayerBackgrounds.PLAIN)
            withTimeout(3000) {
                while (look.playerBackground() != PlayerBackgrounds.PLAIN) kotlinx.coroutines.yield()
            }
            assertEquals(before, look.load())
            route.value = DownloadNetwork.Offline
            policy.state.first { it.network == DownloadNetwork.Offline }
            val offline = restart()
            val cached = checkNotNull(offline.backgrounds)
            cached.open(offline)
            assertEquals(PlayerBackgrounds.PLAIN, cached.selection.value)
            assertTrue(cached.bitmap(aqsa, true).height > 0)
            assertEquals(3, network.requests.size)
            cached.choose(aqsa.id)
            withTimeout(3000) { while (look.playerBackground() != aqsa.id) kotlinx.coroutines.yield() }
            store.remove(aqsa)
            route.value = DownloadNetwork.Wifi
            policy.state.first { it.network == DownloadNetwork.Wifi }
            val again = restart()
            val library = checkNotNull(again.backgrounds)
            library.open(again)
            withTimeout(3000) { library.loading.first { !it } }
            assertEquals(PackState.NotYet, again.stateOf(aqsa.id))
            assertEquals(list, network.requests.last().url)
            assertEquals(4, network.requests.size)
        } finally {
            job.cancelAndJoin()
            FileSystem.SYSTEM.deleteRecursively(root)
        }
    }
}
