package com.example.quran.core.download.install

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.WifiRequired
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * The queue and the state of every pack, for the screens. It lives as long as the app (its [scope] is the app's), so leaving the Downloads
 * page changes nothing: a pack goes on and the page, opened again, shows where it is. One pack runs at a time, the rest wait in the order asked.
 * What the reader asked for and has not finished is saved with [DownloadStore.saveQueue], so after a restart those packs show as paused with
 * what they kept and the reader decides (Project_Manag/Docs/Investigation/Downloads/processing_And_State.md).
 *
 * It is meant to be called from one thread, the main one: the state flow is how every other thread reads it.
 * [builtIn] are the ids of packs that are already in the app itself, they are ready and cannot be removed.
 */
class DownloadCenter(
    packs: List<DownloadPack>,
    private val installer: PackInstaller,
    private val store: DownloadStore,
    private val scope: CoroutineScope,
    builtIn: Set<String> = emptySet(),
    val policy: DownloadPolicy? = null,
    catalogueComplete: Boolean = true,
) {
    /** Every pack the center knows. It grows with [add], and a screen that reads it again after [states] changed sees the new ones. */
    var packs: List<DownloadPack> = packs
        private set
    private val byId = packs.associateBy { it.id }.toMutableMap()
    val builtInIds: Set<String> = builtIn
    private val _states = MutableStateFlow(store.initialStates(packs, builtIn))
    val states: StateFlow<Map<String, PackState>> = _states.asStateFlow()

    // Said once for every pack that was installed while the app ran, for whatever wants to mark the moment (a light tick). A pack that was already
    // on the phone, or built in, never comes through here.
    private val _arrived = MutableSharedFlow<DownloadPack>(extraBufferCapacity = ARRIVED_BUFFER)
    val arrived: SharedFlow<DownloadPack> = _arrived.asSharedFlow()

    private val waiting = ArrayDeque<DownloadPack>()
    private var running: Pair<DownloadPack, Job>? = null
    private var worker: Job? = null
    private val discardAfterStop = mutableSetOf<String>()
    private val cleanup = mutableMapOf<String, Job>()
    private val unregistered = store.savedQueue().filter { it !in byId }.toMutableSet()
    val inventoryRevision: StateFlow<Long> = store.changes
    val availabilityRevision: StateFlow<Long> = store.availabilityChanges
    private val _protections = MutableStateFlow<Map<String, String>>(emptyMap())
    val protections: StateFlow<Map<String, String>> = _protections.asStateFlow()
    private val _catalogueComplete = MutableStateFlow(catalogueComplete)
    val catalogueReady = _catalogueComplete.asStateFlow()
    private val removals = DownloadRemovals(store, scope, ::stopForRemoval, ::finishRemoval)
    val removalState = removals.state
    private val allowed: Boolean get() = policy?.allowsTransfer != false
    private var wasWifiOnly = policy?.state?.value?.wifiOnly == true
    private fun canRun(pack: DownloadPack): Boolean = allowed || store.hasCompleteInput(pack)
    private fun queuedState(pack: DownloadPack): PackState = if (canRun(pack)) PackState.Waiting else PackState.WaitingForWifi

    /** A selected optional resource must be replaced explicitly before any screen can remove its request. */
    private val protectionOwners = mutableMapOf<String, Map<String, String>>()
    fun protect(reasons: Map<String, String>, owner: String = "fonts") {
        check(reasons.keys.all { it in byId }) { "Cannot protect unknown download IDs: ${reasons.keys - byId.keys}" }
        protectionOwners[owner] = reasons
        _protections.value = protectionOwners.values.flatMap { it.entries }.associate { it.toPair() }
    }

    init {
        if (policy != null) scope.launch(start = CoroutineStart.UNDISPATCHED) {
            policy.state.collect { refreshPolicy() }
        }
        // A corrupted shared file can invalidate several receipts, including packs sharing other paths in those receipts.
        // Observe every availability mutation; collectLatest cancels stale disk checks without introducing another transfer queue.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.availabilityChanges.collectLatest {
                val (revision, available) = store.availability(this@DownloadCenter.packs)
                if (revision != store.revision) return@collectLatest
                _states.update { states -> states.mapValues { (id, state) ->
                    if (id !in builtInIds && id in available && (state == PackState.Ready || state == PackState.NotYet)) {
                        if (available.getValue(id)) PackState.Ready else PackState.NotYet
                    } else state
                } }
            }
        }
    }

    fun pack(id: String): DownloadPack = byId[id] ?: error("There is no pack with the id $id")

    /**
     * Makes more packs known, for a kind whose list is too big to hold from the start (the recitations: a hundred and fourteen packs of many files for each
     * reciter). A pack that is already known stays as it is, so asking twice is harmless. The disk says where each new pack is: ready, kept in part, or not yet.
     */
    fun add(more: List<DownloadPack>) {
        val fresh = more.filter { it.id !in byId }
        if (fresh.isEmpty()) return
        register(fresh, store.initialStates(fresh, emptySet()))
    }

    private fun register(fresh: List<DownloadPack>, initial: Map<String, PackState>) {
        fresh.forEach { byId[it.id] = it }
        packs = packs + fresh
        _states.update { it + initial }
        unregistered.removeAll(fresh.map { it.id }.toSet())
    }

    suspend fun finishCatalogue(more: List<DownloadPack>) {
        val fresh = more.filter { it.id !in byId }
        if (fresh.isNotEmpty()) {
            var snapshot = store.catalogueStates(fresh)
            // A receipt published while the main thread resumed invalidates that disk view.
            while (snapshot.first != store.revision) snapshot = store.catalogueStates(fresh)
            register(fresh, snapshot.second)
        }
        check(unregistered.isEmpty()) { "The complete download catalogue does not recognise saved requests: $unregistered" }
        _catalogueComplete.value = true
    }

    /** All extra requests, including partials; borrowed availability is not an additional request. */
    fun removalPlan(): DownloadRemovalPlan? {
        if (!catalogueReady.value || removalState.value != null) return null
        // Most catalogue entries were never requested. Progress redraws must not stat every one of their staging folders.
        val extra = packs.filter { pack -> pack.id !in builtInIds && when (val state = stateOf(pack.id)) {
            PackState.NotYet -> false
            PackState.Ready -> owns(pack.id)
            is PackState.Failed -> state.hasRequest || state.keptBytes > 0
            else -> true
        } }
        return DownloadRemovalPlan(extra.filter { it.id !in _protections.value }, extra.filter { it.id in _protections.value }.map { it.title })
    }

    fun removeDownloads() {
        val plan = checkNotNull(removalPlan()) { "Cannot remove downloads while their catalogue is loading or another removal is running" }
        removals.remove(plan.packs)
    }

    private suspend fun stopForRemoval(ids: Set<String>) {
        waiting.removeAll { it.id in ids }
        running?.let { (pack, job) ->
            if (pack.id !in ids && stateOf(pack.id) is PackState.Working) { waiting.addFirst(pack); set(pack.id, queuedState(pack)) }
            job.cancel()
        }
        _states.update { it + ids.associateWith { PackState.NotYet } }
        saveQueue()
        worker?.join()
        cleanup.values.toList().forEach { it.join() }
        // A publication that won the cancellation race is removed too, after its installer has fully closed.
        _states.update { states -> states.mapValues { (id, state) ->
            if (id in ids && (state == PackState.Ready || state == PackState.NotYet)) PackState.NotYet else state
        } }
    }

    private fun finishRemoval(ids: Set<String>) {
        // A fresh request may have been queued, or manually paused, while the old files were being deleted.
        _states.update { states -> states.mapValues { (id, state) ->
            if (id in ids && state is PackState.Paused) PackState.Paused(store.keptBytes(pack(id))) else state
        } }
        refreshPolicy()
    }

    private fun refreshPolicy() {
        val wifiOnly = policy?.state?.value?.wifiOnly == true
        val requireWifiBinding = wifiOnly && !wasWifiOnly
        wasWifiOnly = wifiOnly
        val active = running
        if (active != null && stateOf(active.first.id) is PackState.Working &&
            (!canRun(active.first) || (requireWifiBinding && !store.hasCompleteInput(active.first)))) {
            waiting.addFirst(active.first)
            active.second.cancel()
        }
        _states.update { states -> states + waiting.associate { it.id to queuedState(it) } }
        saveQueue()
        if (allowed || waiting.any { stateOf(it.id) == PackState.Waiting }) startWorker()
    }

    fun stateOf(id: String): PackState = _states.value[id] ?: error("There is no pack with the id $id")

    /** Data available through another requested pack is usable, but does not acquire an unrequested removal/ownership receipt. */
    fun owns(id: String): Boolean = id in builtInIds || store.owns(pack(id))
    fun sharesFiles(id: String): Boolean = store.sharedWithOthers(pack(id))

    /** Queue phases are not availability: a bulk removal or a fresh ownership request can change them before files change. */
    suspend fun availableIds(kind: AssetKind): Set<String> {
        val ofKind = packs.filter { it.kind == kind }
        val (_, available) = store.availability(ofKind)
        return ofKind.filter { it.id in builtInIds || available[it.id] == true }.map { it.id }.toSet()
    }

    /** Asks for the pack: it joins the queue, or continues from what a stopped try kept. A ready pack stays as it is. */
    fun get(id: String) {
        val pack = pack(id)
        val removing = cleanup[id]?.isActive == true || id in removalState.value?.ids.orEmpty()
        when (stateOf(id)) {
            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> return
            PackState.Ready -> if (!removing && owns(id)) return
            else -> Unit
        }
        waiting.addLast(pack)
        set(id, queuedState(pack))
        saveQueue()
        if (canRun(pack)) startWorker()
    }

    /** Stops the pack where it is, keeping what arrived. The reader continues it with [get]. */
    fun pause(id: String) {
        val pack = pack(id)
        check(id !in builtInIds) { "${pack.title} is part of the app, not a pausable download" }
        waiting.remove(pack)
        val current = running
        if (current?.first == pack) current.second.cancel()
        set(id, PackState.Paused(store.keptBytes(pack)))
        saveQueue()
    }

    /** Stops the pack and throws away what arrived. */
    fun discard(id: String) {
        val pack = pack(id)
        check(stateOf(id) != PackState.Ready || id !in _protections.value) { "Cannot discard $id: ${_protections.value[id]}" }
        pause(id)
        // A running install may still be closing its files. The worker owns cleanup after joining it, including a publication that just completed.
        if (running?.first == pack) discardAfterStop.add(id) else removeFiles(pack)
        set(id, PackState.NotYet)
        saveQueue()
    }

    /** Takes an installed pack off the phone. One that is part of the app itself stays. */
    fun remove(id: String) {
        val pack = pack(id)
        check(stateOf(id) != PackState.Ready || id !in _protections.value) { "Cannot remove $id: ${_protections.value[id]}" }
        check(id !in builtInIds) { "${pack.title} is part of the app and cannot be removed" }
        if (id in cleanup) return
        if (running?.first == pack || stateOf(id) == PackState.Waiting || stateOf(id) == PackState.WaitingForWifi || stateOf(id) is PackState.Working) {
            discard(id)
            return
        }
        check(store.owns(pack) || store.hasClaim(pack)) { "${pack.title} is kept by other downloads; there is no separate request to remove" }
        removeFiles(pack)
    }

    private fun removeFiles(pack: DownloadPack) {
        if (cleanup[pack.id]?.isActive == true) return
        val job = scope.launch(start = CoroutineStart.LAZY) {
            store.remove(pack)
        }
        cleanup[pack.id] = job
        job.start()
    }

    /** Looks at the disk again for a pack shown as ready: one whose files were taken away or changed from outside is no longer ready. */
    fun recheck(id: String) {
        val pack = pack(id)
        if (id !in builtInIds && stateOf(id) == PackState.Ready && !store.isReady(pack)) set(id, PackState.NotYet)
    }

    private fun startWorker() {
        if (removalState.value != null || worker?.isActive == true) return
        worker = scope.launch {
            while (removalState.value == null) {
                // Local verification/ownership can pass a request held for network access, without opening a connection.
                val index = waiting.indexOfFirst(::canRun)
                if (index < 0) break
                val pack = waiting.removeAt(index)
                if (stateOf(pack.id) == PackState.Ready && owns(pack.id)) continue
                runOne(pack)
            }
        }
    }

    private suspend fun runOne(pack: DownloadPack) = coroutineScope {
        // A new Get after Remove/Discard cannot race the previous request's background file cleanup.
        cleanup.remove(pack.id)?.join()
        if (stateOf(pack.id) != PackState.Waiting && stateOf(pack.id) != PackState.WaitingForWifi) return@coroutineScope
        if (!canRun(pack) || removalState.value != null) {
            waiting.addFirst(pack)
            set(pack.id, queuedState(pack))
            return@coroutineScope
        }
        // The first state is set before anything runs: on the main dispatcher a launched install starts at once and may finish, or reach its
        // first byte, before the line after the launch, and a state set there would take the place of the true one.
        set(pack.id, PackState.Working(InstallProgress.Starting))
        val job = launch(start = CoroutineStart.LAZY) {
            try {
                installer.install(pack) { progress ->
                    // A cancelled transfer can report its last chunk from the background: never replace a newer pause/discard/queue choice.
                    _states.update { states -> if (states[pack.id] is PackState.Working) states + (pack.id to PackState.Working(progress)) else states }
                }
                coroutineContext.ensureActive()
                set(pack.id, PackState.Ready)
                _arrived.tryEmit(pack)
            } catch (held: WifiRequired) {
                if (stateOf(pack.id) is PackState.Working) {
                    waiting.addFirst(pack)
                    set(pack.id, queuedState(pack))
                    saveQueue()
                }
            } catch (failure: DownloadFailure) {
                _states.update { states -> if (states[pack.id] is PackState.Working) states + (pack.id to PackState.Failed(failure, store.keptBytes(pack), store.hasClaim(pack))) else states }
            }
        }
        running = pack to job
        job.start()
        try {
            job.join()
        } finally {
            // Finish closing the installer before deleting anything, even if the app scope was cancelled during a discard.
            withContext(NonCancellable) {
                job.join()
                running = null
                if (discardAfterStop.remove(pack.id)) store.remove(pack)
                // A pause can meet publication just before the installer returns. The completed on-disk record decides availability.
                else if (pack.id !in removalState.value?.ids.orEmpty() && store.owns(pack) && store.isReady(pack)) set(pack.id, PackState.Ready)
                saveQueue()
            }
        }
    }

    private fun set(id: String, state: PackState) = _states.update { it + (id to state) }

    private fun saveQueue() {
        val open = _states.value.filterValues { it == PackState.Waiting || it == PackState.WaitingForWifi || it is PackState.Working || it is PackState.Paused || (it is PackState.Failed && it.hasRequest) }.keys
        store.saveQueue((open + unregistered).toList())
    }

}

private const val ARRIVED_BUFFER = 16
