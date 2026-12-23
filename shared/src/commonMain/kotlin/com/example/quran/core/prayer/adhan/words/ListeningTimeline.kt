package com.example.quran.core.prayer.adhan.words

import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.PreviewLoop
import com.example.quran.core.prayer.adhan.words.ours.AdhanPhrase
import com.example.quran.core.prayer.adhan.words.ours.AdhanPhrases
import com.example.quran.core.prayer.adhan.words.ours.AdhanText
import com.example.quran.resources.Res
import com.example.quran.core.prayer.model.Prayer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** All indices refer to the unchanged imported strings. The menu and player share one audible clock. */
internal class ListeningCue(
    val phrase: AdhanPhrase,
    val startMs: Int,
    private val starts: List<Int> = emptyList(),
    val latinRanges: List<IntRange> = emptyList(),
) {
    val arabicRanges = Regex("\\S+").findAll(phrase.arabic).map { it.range }.toList()

    init {
        require(starts.isEmpty() || (starts.size == arabicRanges.size && starts.size == latinRanges.size &&
            starts.first() == startMs && starts.zipWithNext().all { (a, b) -> a < b })) {
            "The word starts and text spans of ${phrase.id} disagree"
        }
    }

    fun wordAt(positionMs: Int): Int = starts.indexOfLast { it <= positionMs }
}

internal class ListeningTimeline(val cues: List<ListeningCue>, private val excludeFromMs: Int? = null) {
    init {
        require(cues.isNotEmpty() && cues.zipWithNext().all { (a, b) -> a.startMs < b.startMs }) {
            "Listening cues must be in playback order, including repeated phrases"
        }
    }

    // After the call, the position is one past the list. Previous can still return to the last phrase.
    fun indexAt(positionMs: Int): Int =
        if (excludeFromMs != null && positionMs >= excludeFromMs) cues.size
        else cues.indexOfLast { it.startMs <= positionMs }.coerceAtLeast(0)

    fun interval(index: Int, lengthMs: Int): PreviewLoop =
        PreviewLoop(cues[index].startMs, minOf(lengthMs, cues.getOrNull(index + 1)?.startMs ?: excludeFromMs ?: lengthMs))

    companion object {
        suspend fun load(voice: AdhanVoice, updates: TimingSource?): ListeningTimeline? {
            // A session keeps its immutable timeline, even if a correction arrives during playback.
            updates?.current(voice.id)?.let { return it }
            val text = AdhanText.load(Drafts.Refused)
            // Automatic breath estimates are deliberately excluded, even when testing the word study.
            val times = text.times[voice.id]?.takeUnless { it.draft } ?: return null
            return ListeningTimeline(times.phrases.map {
                require(it.endMs <= voice.durationMs) { "Phrase past the end of ${voice.id}" }
                ListeningCue(text.words.of(it.id), (it.startMs - voice.startMs).coerceAtLeast(0))
            })
        }

        internal suspend fun decoder(): TimingDecoder {
            val latin = Res.readBytes("files/adhan/latin_spans.json").decodeToString(throwOnInvalidSequence = true)
            return TimingDecoder(AdhanText.load(Drafts.Refused).words, Json.decodeFromString(latin))
        }
    }
}

internal class TimingDecoder(private val words: AdhanPhrases, private val latin: Map<String, List<Int>>) {
    fun decode(voice: AdhanVoice, data: String): ListeningTimeline {
        val row = Json.decodeFromString<RecordingCues>(data)
        require(row.schema == 1 && row.version == 1 && row.origin == "ours" && row.status in PUBLISHED &&
            row.granularity == "word" && row.timeBase == "original_file_ms") { "Unsupported timing document for ${voice.id}" }
        val order = buildList {
            repeat(4) { add("allahu-akbar") }
            for (id in listOf("shahada-tawhid", "shahada-risalah", "hayya-salah", "hayya-falah")) repeat(2) { add(id) }
            if (voice.supports(Prayer.FAJR)) repeat(2) { add("salatu-khayr") }
            addAll(listOf("allahu-akbar", "allahu-akbar", "la-ilaha"))
        }
        require(row.phrases.map { it.phrase } == order) { "Unexpected phrase order for ${voice.id}" }
        val file = row.recording
        require(file.id == voice.id && file.matches(voice)) {
            "Listening study does not match the reviewed file for ${voice.id}"
        }
        require((row.excludeFromMs != null) == (voice.id in setOf("malmo-2012", "andrewler")) &&
            (row.excludeFromMs == null || row.excludeFromMs < file.duration)) { "Invalid speech boundary for ${file.id}" }
        val end = row.excludeFromMs ?: file.duration
        require(end > file.opening && end <= file.duration) { "Invalid timing cutoff ${end}ms for ${voice.id}" }
        var previous = -1
        return ListeningTimeline(row.phrases.map { occurrence ->
            val phrase = words.of(occurrence.phrase)
            val starts = occurrence.starts.map { original ->
                // Convert the original file clock exactly once, before seeking, looping or drawing.
                val elapsed = original - file.opening
                require(original in file.opening until end && elapsed > previous) {
                    "Invalid word start $original for ${file.id}, ${phrase.id}"
                }
                previous = elapsed
                elapsed
            }
            var offset = 0
            val ranges = latin.getValue(phrase.id).map { width ->
                require(width > 0) { "Empty Latin span for ${phrase.id}" }
                val from = offset
                offset += width
                from until offset
            }
            require(offset == phrase.transliteration.length && starts.isNotEmpty()) { "Invalid alignment for ${phrase.id}" }
            ListeningCue(phrase, starts.first(), starts, ranges)
        }, row.excludeFromMs?.minus(file.opening))
    }
}

@Serializable
private data class RecordingCues(
    val schema: Int, val status: String, val origin: String, val granularity: String,
    @SerialName("time_base") val timeBase: String,
    val masked: Map<String, String> = emptyMap(),
    val version: Int, val recording: Identity, val phrases: List<Occurrence>,
    @SerialName("exclude_from_ms") val excludeFromMs: Int? = null,
)

@Serializable
private data class Identity(
    val id: String,
    val provider: String,
    val muezzin: String? = null,
    val label: String? = null,
    val url: String,
    val bytes: Long,
    @SerialName("duration_ms") val duration: Int,
    @SerialName("playback_start_ms") val opening: Int,
) {
    fun matches(voice: AdhanVoice): Boolean {
        if (bytes != voice.pack.bytes || duration != voice.durationMs || opening != voice.startMs ||
            provider != voice.pack.provider.displayName) return false
        // Commons identifies its source page. AlAdhan identifies the original media URL.
        // The label or muezzin in a timing file is only the name the recording had when the timings were made: the name shown lives in
        // our own list alone, so a corrected name (owner, 2026-12-17) needs no new timing release and older apps keep matching.
        // Comparing it stopped the app at its start on every phone that held the times (Ahmad Al Nufais, 2026-12-23).
        return when (voice.pack.provider) {
            DataProvider.Commons -> label != null && muezzin == null && url == voice.sourcePage
            DataProvider.AlAdhan -> muezzin != null && label == null && url == voice.pack.files.single().url
            else -> false
        }
    }
}

@Serializable
private data class Occurrence(val phrase: String, @SerialName("word_starts_ms") val starts: List<Int>,
    @SerialName("opening_uncertain") val uncertain: Boolean = false)
