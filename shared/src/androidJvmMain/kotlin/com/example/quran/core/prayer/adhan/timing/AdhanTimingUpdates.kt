package com.example.quran.core.prayer.adhan.timing

import com.example.quran.core.download.brotli.BrotliDelivery
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicyState
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.adhan.words.TimingStatus
import com.example.quran.core.prayer.adhan.words.TimingUpdates
import com.example.quran.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okio.Path.Companion.toPath

/** One serialized writer per download center. The server sees ordinary file requests, never an inventory. */
class AdhanTimingUpdates(privateRoot: String) : TimingUpdates() {
    private val directory = privateRoot.toPath() / "adhan-timings"
    private val requests = Channel<Request>(Channel.UNLIMITED)
    private data class Request(
        val manual: Boolean = false, val add: Set<String> = emptySet(),
        val remove: Set<String> = emptySet(), val dismiss: Boolean = false,
    )

    internal override val status = MutableStateFlow(TimingStatus())
    @Volatile private var loaded = emptyMap<String, ListeningTimeline>()
    // A cold alarm has no download center. Read its immutable receipt without starting transfers or repairing it.
    internal override suspend fun local(id: String): ListeningTimeline? {
        val store = TimingStore(directory, AdhanVoices.load(), ListeningTimeline.decoder())
        store.restore(readOnly = true)
        return store.timelines[id]
    }

    internal override suspend fun current(id: String): ListeningTimeline? {
        // Wait for the first local read only, never for a connection.
        status.first { it.voices.isNotEmpty() }
        return loaded[id]
    }
    internal override fun check(add: Set<String>) { requests.trySend(Request(manual = true, add = add)) }
    internal override fun remove(ids: Set<String>) { requests.trySend(Request(remove = ids)) }
    internal override fun dismiss() { requests.trySend(Request(dismiss = true)) }

    internal override fun start(center: DownloadCenter, fetcher: PolicyFileFetcher, scope: CoroutineScope) {
        val network = checkNotNull(center.policy).state
        val available = center.availableIds(AssetKind.Adhan)
        scope.launch(Dispatchers.IO) {
            val voices = AdhanVoices.load()
            val names = voices.associate { it.id to it.name }
            val store = TimingStore(directory, voices, ListeningTimeline.decoder())
            val delivery = BrotliDelivery(fetcher, directory, "https://assets.tatmain.javedab.com/adhan/timings/",
                "adhan/timings", Res.readBytes("files/adhan/timings-public.der"), 65536)
            store.restore()
            launch {
                combine(available, network) { ids, policy -> ids to policy }.collect { requests.send(Request()) }
            }
            launch {
                while (true) {
                    delay(60 * 60 * 1000L)
                    requests.send(Request())
                }
            }
            for (request in requests) {
                val audio = available.first().mapTo(mutableSetOf()) { it.removePrefix("adhan:") }
                val route = network.value
                var problem: String? = null
                fun publish(busy: Boolean = false) {
                    loaded = store.timelines
                    val saved = store.receipt
                    val wanted = saved.selected + audio
                    val pending = wanted.filterTo(mutableSetOf()) { it !in loaded || saved.latest[it] != saved.installed[it] }
                    status.value = TimingStatus(names, loaded.keys, pending, saved.checkedAt, saved.release,
                        busy, saved.notice, problem, saved.selected)
                }
                try {
                    if (request.dismiss) {
                        store.commit(store.receipt.copy(notice = null))
                        problem = status.value.problem
                        continue
                    }
                    if (request.add.isNotEmpty() || request.remove.isNotEmpty()) store.commit(store.receipt.copy(notice = null))
                    store.select(audio, request.add, request.remove)
                    val saved = store.receipt
                    val wanted = saved.selected + audio
                    val due = System.currentTimeMillis() - saved.checkedAt !in 0L until 86_400_000L
                    val missing = wanted.any { it !in store.timelines || saved.latest[it] != saved.installed[it] }
                    problem = route.holdReason()
                    if (problem != null || (!request.manual && !due && !missing)) continue
                    publish(busy = true)
                    refresh(store, delivery, wanted)
                } catch (_: WifiRequired) {
                    problem = "Waiting for Wi-Fi"
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    System.err.println("Adhan timing verification failed: $failure")
                    problem = "Couldn’t check word timings. Try again."
                } finally {
                    publish()
                }
            }
        }
    }

    private suspend fun refresh(store: TimingStore, delivery: BrotliDelivery, wanted: Set<String>) {
        // The signed catalogue can turn over between the index and a file. Retry against one fresh batch.
        repeat(2) { attempt ->
            try {
                store.refresh(delivery.open(), wanted, System::currentTimeMillis)
                return
            } catch (failure: Exception) {
                if (failure is CancellationException || attempt == 1) throw failure
            }
        }
    }
}

private fun DownloadPolicyState.holdReason(): String? = when {
    network == DownloadNetwork.Offline -> "Waiting for a connection"
    !allowsTransfer -> "Waiting for Wi-Fi"
    else -> null
}
