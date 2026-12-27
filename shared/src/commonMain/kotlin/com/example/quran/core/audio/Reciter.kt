package com.example.quran.core.audio

import com.example.quran.core.audio.timing.qud.QudVoice
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.model.AyahRef

/**
 * A voice the Quran can be heard in. [id] is the id of the recitation in its source (see [AudioSource]) and is what the
 * settings file stores. [folder] is the folder that holds this reciter's files, so the same layout works on the device
 * and in a download. [shape] says how the recitation is cut into files. [details] says what is known about the recording (feature A13).
 * [samePersonAs] is the id of another voice of the same man, whose pictures this one shows too (Al-Husary's Mujawwad shows Al-Husary's).
 */
data class Reciter(
    val id: String,
    val name: String,
    val folder: String,
    val source: AudioSource,
    val details: ReciterDetails,
    val shape: AudioShape = AudioShape.PerAyah,
    val samePersonAs: String? = null,
) {
    /**
     * Whether this voice can start the surah at an ayah: a file per ayah always can, a surah in one file only when its times belong to its file (the surahs in [AudioShape.PerSurah.withoutTimes] play whole
     * from their start). The queue is built from this answer and the reader asks it before it offers "from here", so an offer never promises what the recording cannot do.
     *
     * When a surah "starts at its beginning" or the player cannot name its ayah, it is this answer, not the download: a surah that streams starts at its ayah like an installed one (`StreamedStartTest`).
     * About a quarter of the surah recordings of the catalogue have no usable times, for four reasons (a table missing, with another count of rows, made for another take, or off the pauses): look in
     * Project_Manag/Docs/Assets/Reciters/known_Issues.md ("A surah that plays whole") and run `Catalogue/timing_gaps.py` before looking at the player.
     */
    fun startsAtAyah(surah: Int): Boolean = timesFrom(surah) != TimesSource.None

    /** Whose times say where each ayah of [surah] begins: one source for a surah, decided by the build, never two that could disagree. */
    fun timesFrom(surah: Int): TimesSource = when (shape) {
        AudioShape.PerAyah -> TimesSource.Files
        is AudioShape.PerSurah -> when {
            shape.qud != null && surah !in shape.qud.notTaken -> TimesSource.Qud
            surah in shape.withoutTimes -> TimesSource.None
            else -> TimesSource.Published
        }
    }

    /** Whether the recording of [surah] has a fault that QUD reports: the player says so while it plays, as QUD asks for the recitations whose times are taken from it. */
    fun faultReported(surah: Int): Boolean = (shape as? AudioShape.PerSurah)?.qud?.let { surah in it.faulty } == true

    /** The name of one ayah's file in a [AudioShape.PerAyah] recitation: surah and ayah as three digits each, like 002255.mp3. */
    fun fileName(ref: AyahRef): String = "${pad(ref.surah)}${pad(ref.ayah)}.mp3"

    /** The name of a surah's file in a [AudioShape.PerSurah] recitation, like 002.mp3. */
    fun surahFileName(surah: Int): String = "${pad(surah)}.mp3"

    /** The folder of the ayah times of a [AudioShape.PerSurah] recitation, next to [folder]. */
    val timesFolder: String get() = "$folder-timings"

    /** The name of a surah's ayah times, like 002.json. */
    fun timesFileName(surah: Int): String = "${pad(surah)}.json"

    private fun pad(number: Int) = number.toString().padStart(3, '0')
}

/**
 * What a page tells where a voice cannot start at an ayah (see [Reciter.startsAtAyah]): one sentence on every page that offers "from here" or Listen, so the listener learns it once. The reader's two
 * strips and the page of a dua use it.
 */
val CANNOT_START_AT_AYAH: String get() = PlayerQueueText.cannotStart

/** What the player says while a surah plays whose recording has a fault by QUD's report, as QUD asks of everyone who uses its times for such a recitation. */
val FAULT_REPORTED: String get() = PlayerQueueText.fault

/**
 * What is known about a recording, for the details under the reciter choice (feature A13). [recitation] is the narration and style in the
 * words the source uses, or null when the source does not say: the app never fills that in from memory. [bitrate] is how the audio is
 * encoded, as measured on the files.
 */
class ReciterDetails(val recitation: String?, private val bitrateWords: () -> String) {
    val bitrate: String get() = bitrateWords()
}

/** The files of a recording are not all encoded alike: "96 to 128 kbps". The generated list of voices (buildSrc, GenerateReciterCatalogue.kt) says it with this too. */
fun bitrateBetween(lowest: Int, highest: Int): String = PlayerQueueText.bitrateBetween(lowest, highest)

/** How a recitation is cut into files. The two shapes need different playing, see [PlaybackController]. */
sealed interface AudioShape {
    /** One file per ayah, queued one after the other. Every ayah starts where its file starts. */
    data object PerAyah : AudioShape

    /**
     * One file per surah, and a list of the start of every ayah in it (see [AyahTimes]). The surah is one continuous
     * recording and the ayah is read off the playing position. [withoutTimes] are the surahs whose times were found not to
     * belong to their file (Quran_Resources: Project_Manag/Docs/Internal/Categories/audio.md): they play from the start of the file and nothing
     * follows along, because times are never guessed. The build writes the set from `timing_rejected` of the verification evidence (`GenerateReciterCatalogue.kt`); only Raad Al-Kurdi's is written by hand.
     * A surah lands in it when its table is missing, lists another count of ayat (nine voices have one row too many in nearly every surah and wait to be checked again with the lead-in rule; Abdulbasit's were taken in 2026-12-02), ends far from the end of the file or does not match the pauses:
     * the causes, the count and what is open are in Project_Manag/Docs/Assets/Reciters/known_Issues.md.
     * [qud] names the recitation of QUD whose times the voice takes (owner, 2026-12-01: audio from MP3Quran, times from QUD): its surahs but for [QudVoice.notTaken] read their times there, the others as above.
     */
    data class PerSurah(val withoutTimes: Set<Int>, val qud: QudVoice? = null) : AudioShape {
        init {
            require(qud == null || qud.notTaken.containsAll(withoutTimes)) { "A surah cannot be without times and take QUD's: ${withoutTimes - qud!!.notTaken}" }
        }
    }
}

/** Where the times of a surah come from: its own files, the list its provider publishes, QUD's release, or nowhere. */
enum class TimesSource { Files, Published, Qud, None }

/** Where a recitation comes from, for the credits. The credit says where we get it from and no more: whose a recording is, is not ours to state (owner, 2026-12-02). */
enum class AudioSource(val displayName: String, private val creditWords: () -> String, val address: String, val provider: DataProvider) {
    AlQuranCloud(
        "Al Quran Cloud",
        { PlayerQueueText.fromIslamicNetwork },
        "alquran.cloud",
        DataProvider.IslamicNetwork,
    ),
    MP3Quran(
        "MP3Quran.net",
        { PlayerQueueText.fromMp3Quran },
        "mp3quran.net",
        DataProvider.MP3Quran,
    );

    val credit: String get() = creditWords()
}

/** Held voices plus complete remotely inspected sources. New recordings require full-file evidence, never just an API listing. */
object Reciters {
    // Checked on 2026-10-10. The Al Quran Cloud record of both editions says only "audio, verse by verse", it names no narration or style
    // (EveryAyah lists the Mujawwad and Muallim recordings of Husary as sets of their own and names no style for the plain one), so the
    // recitation stays unstated. The bitrate is 64 kbps in every file measured (ffprobe, surahs 1, 36 and 114) and is in the folder name.
    val Alafasy = Reciter(
        id = "ar.alafasy",
        name = "Mishary Alafasy",
        folder = "ar.alafasy-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { "64 kbps" }),
    )
    val Husary = Reciter(
        id = "ar.husary",
        name = "Mahmoud Khalil Al-Husary",
        folder = "ar.husary-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { "64 kbps" }),
    )

    /**
     * Set 221 of MP3Quran.net. Surahs 23 and 100 have no times: the times of 23 end 49 seconds after its file does, and the
     * quiet moments of 100 do not sit at its boundaries more than at other places (`check_timings.py`, Audio category page).
     * The recitation is how MP3Quran.net's reciters API names set 221 (checked 2026-10-10). The bitrate was measured on all 114 files with ffprobe:
     * 97 are 128 kbps, 15 are 192 kbps, one is 96 and one is 320.
     */
    val RaadAlKurdi = Reciter(
        id = "mp3quran.221",
        name = "Raad Al-Kurdi",
        folder = "raad-kurdi-r1",
        source = AudioSource.MP3Quran,
        details = ReciterDetails(recitation = "Rewayat Hafs A'n Assem - Murattal", bitrateWords = { PlayerQueueText.bitrateMostly128 }),
        shape = AudioShape.PerSurah(withoutTimes = setOf(23, 100)),
    )

    // Six more voices of the Islamic Network, one file per ayah like the two above, fetched on 2026-10-11 with fetch_audio.py (edition at 64 kbps). The source
    // names no recitation or style for any of them ("audio, verse by verse", the same as for Alafasy), so none is stated here either. The names are written the
    // way they are usually written in Latin letters, the id is the edition of the source. The bitrate is what ffprobe measured on every file we hold, not what the
    // folder name asks for. Ajamy's 95 files that start in the middle of a frame were taken after they were shown to be mp3. Muaiqly was the sixth of them until
    // 2026-12-02 and is now MP3Quran's set 102 (below).
    val Sudais = Reciter(
        id = "ar.abdurrahmaansudais",
        name = "Abdul Rahman Al-Sudais",
        folder = "ar.abdurrahmaansudais-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { "64 kbps" }),
    )
    val Shuraim = Reciter(
        id = "ar.saoodshuraym",
        name = "Saud Al-Shuraim",
        folder = "ar.saoodshuraym-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { "128 kbps" }),
    )
    val Ajamy = Reciter(
        id = "ar.ahmedajamy",
        name = "Ahmed Al-Ajamy",
        folder = "ar.ahmedajamy-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { "64 kbps" }),
    )
    val Hudhaify = Reciter(
        id = "ar.hudhaify",
        name = "Ali Al-Hudhaify",
        folder = "ar.hudhaify-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { PlayerQueueText.bitrateMostly64 }),
    )
    val Shaatree = Reciter(
        id = "ar.shaatree",
        name = "Abu Bakr Al-Shatri",
        folder = "ar.shaatree-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { PlayerQueueText.bitrateFew128 }),
    )

    // Two more voices of the Islamic Network, one file per ayah, fetched on 2026-12-03 with fetch_audio.py: every ayah has its own file, so they follow along in every surah
    // without ayah times. MP3Quran has both too, but no times for Jibreel's set 111. Jibreel is published only at 128 (64 answers 403), and his files measure 64 to 70 kbps
    // (ffprobe on all 6,236); the Mujawwad files are 64 kbps, two at 128. The source names no recitation; "Mujawwad" is in its own name of the edition.
    val Jibreel = Reciter(
        id = "ar.muhammadjibreel",
        name = "Muhammad Jibreel",
        folder = "ar.muhammadjibreel-128kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { bitrateBetween(64, 70) }),
    )
    val HusaryMujawwad = Reciter(
        id = "ar.husarymujawwad",
        name = "Mahmoud Khalil Al-Husary (Mujawwad)",
        folder = "ar.husarymujawwad-64kbps",
        source = AudioSource.AlQuranCloud,
        details = ReciterDetails(recitation = null, bitrateWords = { PlayerQueueText.bitrateTwo128 }),
        samePersonAs = "ar.husary",
    )

    /**
     * Maher Al-Muaiqly: MP3Quran's set 102 with QUD's times since 2026-12-02 (owner, 2026-12-01). The Islamic Network missed four of his ayat, which came from EveryAyah;
     * MP3Quran has them all. The build makes him from the verified evidence like every set of MP3Quran, and he keeps his place below, so his mark stays his.
     */
    val Muaiqly: Reciter = com.example.quran.core.audio.catalogue.ExpandedReciters.all.single { it.id == "mp3quran.102" }

    // The order is the order of the page of the reciters, and each reciter's mark comes from its place here: add a new voice at the end, never in the middle.
    // Alafasy: not offered for now (owner, 2026-12-11); the entry stays for later. He comes back at the front of this list, where his place and every mark were.
    val all = listOf(/* Alafasy, */ Husary, Sudais, Shuraim, Muaiqly, Ajamy, Hudhaify, Shaatree, RaadAlKurdi) + com.example.quran.core.audio.catalogue.ExpandedReciters.all.filter { it !== Muaiqly } +
        listOf(Jibreel, HusaryMujawwad)

    /**
     * The ids a voice had before it moved to another recording of the same reciter, with the id it has now. A saved choice and the lists of pictures still carry the old one,
     * so both read it through [currentId]. An id that is neither here nor in [all] still stops the app ([byId]).
     */
    private val formerIds = mapOf("ar.mahermuaiqly" to "mp3quran.102")

    /**
     * The voices that are not offered ([Alafasy], owner, 2026-12-11) but that the lists we read still name: the recitation catalogue of Quran_Resources and the hosted list of faces.
     * Those two skip exactly these ids ([isWithdrawn]); any other id they name that is not in [all] still stops the app ([byId]).
     */
    private val withdrawnIds = setOf(Alafasy.id)

    fun isWithdrawn(id: String): Boolean = currentId(id) in withdrawnIds

    fun currentId(id: String): String = formerIds[id] ?: id

    /** The reciter with this id. An id that is not here is broken data, so this stops instead of choosing another. */
    fun byId(id: String): Reciter = all.firstOrNull { it.id == id } ?: error("There is no reciter with the id $id")
}
