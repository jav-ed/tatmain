package com.example.quran.core.prayer.adhan

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AdhanVoice(val id: String, val name: String, val author: String, val sourcePage: String, val pack: DownloadPack,
    val startMs: Int, val prayers: Set<Prayer>, val sourceTitle: String, val processingNotice: String,
    /** The whole recording, measured on the held file; the reader hears it from [startMs] on. */
    val durationMs: Int) {
    /** What the reader hears: the recording from its reviewed opening to its end. */
    val lengthMs: Int get() = durationMs - startMs

    /** Prayer eligibility belongs to this exact reviewed recording, never to a performer's name or a filename guess. */
    fun supports(prayer: Prayer): Boolean = prayer in prayers

    // Only this recording may be chosen separately for Fajr without the extra phrase.
    // Keep the reviewed prayers intact for labels, downloads and bulk selection.
    fun optionalForFajr(prayer: Prayer?): Boolean = prayer == Prayer.FAJR && id == AdhanVoices.AHMAD_ID && !supports(prayer)
    fun canChooseFor(prayer: Prayer): Boolean = supports(prayer) || optionalForFajr(prayer)
    val canBeDefault: Boolean get() = CallSettings.REGULAR.all { supports(it) }
}

/**
 * The tiny catalogue ships, the audio does not. Build verification owns source identities and our HTTPS delivery origin. The voices we host come first,
 * then the ones the reader downloads straight from AlAdhan ([AlAdhanVoices]).
 */
object AdhanVoices {
    internal const val AHMAD_ID = "aladhan-a1"
    const val DEFAULT_ID = AHMAD_ID

    fun defaultVoice(id: String, voices: List<AdhanVoice>): AdhanVoice =
        checkNotNull(voices.singleOrNull { it.id == id && it.canBeDefault }) {
            "Default adhan '$id' must be in the catalogue and cover all four regular prayers"
        }

    // Retired recordings can survive upgrades in preferences, alarms and the download queue.
    // Only these exact IDs migrate. An unknown ID must still fail validation.
    val retired = setOf("aladhan-a4", "aladhan-a7", "aladhan-a9", "makkah-2013", "shalqar-2014")
    private val lock = Mutex()
    private var loaded: List<AdhanVoice>? = null

    suspend fun load(): List<AdhanVoice> = lock.withLock {
        loaded ?: withContext(Dispatchers.Default) {
            parse(Res.readBytes("files/downloads/adhan.txt").decodeToString(throwOnInvalidSequence = true)) +
                AlAdhanVoices.parse(Res.readBytes(AlAdhanVoices.FILE).decodeToString(throwOnInvalidSequence = true))
        }.also { voices ->
            val repeated = voices.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
            require(repeated.isEmpty()) { "Adhan voice ids repeat across the hosted and AlAdhan lists: $repeated" }
            check(voices.none { it.id in retired }) { "The adhan catalogue includes a retired recording" }
            defaultVoice(DEFAULT_ID, voices)
            loaded = voices
        }
    }

    fun parse(text: String): List<AdhanVoice> {
        val ids = mutableSetOf<String>()
        return text.lineSequence().filter { it.isNotEmpty() }.map { line ->
            val f = line.split('|')
            require(f.size == 15 && f[0].matches(Regex("[a-z0-9-]+")) && ids.add(f[0])) { "Malformed/duplicate adhan catalogue entry: $line" }
            val license = when (f[2]) {
                "CC0" -> License.CC0
                "CC BY-SA 4.0" -> License.CCBySa
                "CC BY 3.0" -> License.CCBy
                else -> error("Unreviewed adhan licence '${f[2]}' for ${f[0]}")
            }
            require(f[1].isNotBlank() && f[9].isNotBlank() && f[8].startsWith("https://commons.wikimedia.org/")) { "Adhan ${f[0]} has no source/author/name" }
            require(f[4].matches(Regex("[a-f0-9]{64}")) && f[5].toLong() in 1..8_000_000) { "Adhan ${f[0]} has an invalid hash or exceeds the bounded audio size" }
            val start = f[10].toIntOrNull()
            require(start != null && start in 0..60_000) { "Adhan ${f[0]} has an invalid reviewed playback start '${f[10]}'" }
            val prayers = f[11].split(',').map { name -> Prayer.entries.firstOrNull { it.name == name }
                ?: error("Adhan ${f[0]} has an unknown supported prayer '$name'") }
            require(prayers.isNotEmpty() && prayers.distinct() == prayers && prayers.all { it in CallSettings.CALLED }) { "Adhan ${f[0]} has duplicate or unsupported prayers '${f[11]}'" }
            require(f[12].isNotBlank() && f[13].isNotBlank()) { "Adhan ${f[0]} needs its original source title and processing notice" }
            val duration = f[14].toIntOrNull()
            require(duration != null && duration in 1_000..600_000 && duration > start) { "Adhan ${f[0]} has an invalid length '${f[14]}' (whole milliseconds, longer than its playback start)" }
            val name = f[3].substringAfterLast('/')
            val purpose = prayers.map { it.name.lowercase().replaceFirstChar { initial -> initial.uppercase() } }.joinedWithAnd()
            val pack = DownloadPack("adhan:${f[0]}", AssetKind.Adhan, f[1], purpose, DataProvider.Commons, license,
                listOf(PackFile(f[6], "Downloads/adhan/$name", f[4], f[5].toLong())), by = f[9], thanked = listOf(f[9], DataProvider.Commons.displayName))
            AdhanVoice(f[0], f[1], f[9], f[8], pack, start, prayers.toSet(), f[12], f[13], duration)
        }.toList().also { require(it.isNotEmpty()) { "The adhan catalogue contains no voices" } }
    }

    suspend fun byId(id: String): AdhanVoice = load().firstOrNull { it.id == id } ?: error("Unknown adhan voice '$id'; no replacement voice can be used")

    /** Saved choices and scheduled playback use the same explicit exceptions as the picker. */
    fun requireChoices(settings: CallSettings, voices: List<AdhanVoice>) {
        settings.voiceIds.forEach { (prayer, id) ->
            val voice = voices.firstOrNull { it.id == id } ?: error("Saved adhan '$id' for $prayer is absent from the reviewed catalogue")
            check(voice.canChooseFor(prayer)) { "Saved adhan '$id' is not reviewed for $prayer; no replacement recording can be used" }
        }
    }
}
