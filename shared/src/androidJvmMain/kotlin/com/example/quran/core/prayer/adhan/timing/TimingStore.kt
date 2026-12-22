package com.example.quran.core.prayer.adhan.timing

import com.example.quran.core.download.brotli.BrotliDelivery
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.adhan.words.TimingDecoder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path

/** One private receipt points at complete immutable files. A newer index never replaces a playing copy. */
@Serializable
internal data class TimingReceipt(
    val release: Long = 0,
    val digest: String = "",
    val checkedAt: Long = 0,
    val latest: Map<String, TimingFile> = emptyMap(),
    val installed: Map<String, TimingFile> = emptyMap(),
    val selected: Set<String> = emptySet(),
    val notice: String? = null,
)

internal class TimingStore(
    private val directory: Path, voices: List<AdhanVoice>, private val decoder: TimingDecoder,
    private val files: FileSystem = FileSystem.SYSTEM,
) {
    private val catalog = voices.associateBy { it.id }
    private val path = directory / "receipt.json"
    var receipt = TimingReceipt()
        private set
    var timelines: Map<String, ListeningTimeline> = emptyMap()
        private set

    fun restore(readOnly: Boolean = false) {
        if (!readOnly) files.createDirectories(directory)
        if (!files.exists(path)) return
        val saved = files.read(path) { Json.decodeFromString<TimingReceipt>(readUtf8()) }
        receipt = saved
        val invalid = mutableListOf<String>()
        timelines = buildMap {
            for ((id, entry) in saved.installed) {
                val voice = catalog.getValue(id)
                entry.validate(voice)
                val target = directory / entry.file
                if (files.metadataOrNull(target)?.size != entry.bytes) {
                    invalid.add(id)
                    continue
                }
                val bytes = files.read(target) { readByteString(entry.bytes) }
                if (bytes.sha256().hex() != entry.sha256) invalid.add(id)
                else put(id, entry.decode(bytes, voice, decoder))
            }
        }
        if (!readOnly && invalid.isNotEmpty()) commit(saved.copy(installed = saved.installed - invalid.toSet()))
    }

    fun commit(next: TimingReceipt) {
        if (next == receipt) return
        val part = directory / "receipt.tmp"
        files.write(part) { writeUtf8(Json.encodeToString(next)) }
        files.atomicMove(part, path)
        receipt = next
    }

    fun select(audio: Set<String>, add: Set<String>, remove: Set<String>) {
        val selected = (receipt.selected + add - audio - remove).intersect(catalog.keys)
        val keep = selected + audio
        val installed = receipt.installed.filterKeys { it in keep }
        commit(receipt.copy(selected = selected, installed = installed,
            notice = receipt.notice.takeIf { installed.size == receipt.installed.size }))
        timelines = timelines.filterKeys { it in keep }
        clean(keep)
    }

    private fun clean(wanted: Set<String>) {
        val keep = (receipt.installed.values + receipt.latest.values.filter { it.id in wanted }).map { it.file }.toSet()
        for (path in files.list(directory)) {
            val name = path.name
            if (name !in keep && (name.matches(Regex("[a-z0-9-]+-v1-[a-f0-9]{64}\\.json")) ||
                    name == "shalqar-2014-v1.json" || name.endsWith(".transfer") || name.endsWith(".decoded"))) files.delete(path)
        }
    }

    suspend fun refresh(batch: BrotliDelivery.Batch, wanted: Set<String>, now: () -> Long) {
        batch.install("index.json") { data ->
            val index = TimingIndex.read(data, catalog.values.toList(), receipt)
            val latest = index.recordings.associateBy { it.id }
            // Persist the high-water mark even if a subsequent transfer is interrupted.
            commit(receipt.copy(release = index.release, digest = data.sha256().hex(), latest = latest))
        }
        val next = mutableMapOf<String, ListeningTimeline>()
        val updates = mutableListOf<String>()
        for (id in wanted) {
            val entry = receipt.latest.getValue(id)
            val voice = catalog.getValue(id)
            val legacy = directory / "$id-v1.json"
            if (files.metadataOrNull(legacy)?.size == entry.bytes && files.read(legacy) { readByteString(entry.bytes) }.sha256().hex() == entry.sha256) {
                files.atomicMove(legacy, directory / entry.file)
            }
            batch.install(entry.file) { data -> next[id] = entry.decode(data, voice, decoder) }
            if (entry != receipt.installed[id]) updates += id
        }
        currentCoroutineContext().ensureActive()
        // Times that arrive with a new voice are part of it and no news. Only a correction is told.
        val corrected = updates.filter { it in receipt.installed }
        val message = when (corrected.size) {
            0 -> receipt.notice
            1 -> "Word timings updated for ${catalog.getValue(corrected.single()).name}."
            else -> "Word timings updated for ${corrected.size} adhan voices."
        }
        commit(receipt.copy(installed = receipt.latest.filterKeys { it in wanted }, checkedAt = now(), notice = message))
        timelines = next
        wanted.forEach { files.delete(directory / "$it-v1.json", mustExist = false) }
        clean(wanted)
    }
}
