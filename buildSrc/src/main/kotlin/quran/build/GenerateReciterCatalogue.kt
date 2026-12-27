package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.security.MessageDigest

/** Only complete, inspected recordings become choices. Large audio stays at its permitted original provider. */
abstract class GenerateReciterCatalogue : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val heldAudio: RegularFileProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val selection: RegularFileProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val qudSelection: RegularFileProperty

    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val remoteEvidence: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val kotlinDir: DirectoryProperty

    @get:OutputDirectory
    abstract val resourcesDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val catalogue = mutableListOf<String>()
        val definitions = mutableListOf<String>()
        val ids = mutableSetOf("mp3quran.221")
        val people = mutableSetOf<Int>()
        addHeldRaad(catalogue)
        val selected = json(selection.get().asFile)
        require(selected["schema"] == 1 && selected["purpose"] == "verified-reciter-catalogue") { "Unsupported reciter selection" }
        val records = selected["recordings"] as? List<*> ?: error("Reciter selection needs its ordered recordings")
        // Which voices take QUD's times, and for which surahs not (select_voices.py). Names and surah numbers only: QUD's data is not in the build.
        val qudRecord = json(qudSelection.get().asFile)
        require(qudRecord["schema"] == 2 && qudRecord["purpose"] == "qud-times-of-our-voices") { "Unsupported selection of QUD's times" }
        val qudVoices = qudRecord.map("voices")
        val qudUsed = mutableSetOf<String>()
        val available = remoteEvidence.files.associateBy { it.name }
        // The explicit append-only selection isolates app builds from the background verification job.
        records.forEach { raw ->
            val chosen = raw as Map<*, *>
            val file = requireNotNull(available[chosen.string("file")]) { "Selected reciter evidence is missing: ${chosen["file"]}" }
            val bytes = file.readBytes()
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            require(hash == chosen.string("sha256")) { "Previously adopted reciter evidence changed: $file" }
            val record = json(file)
            require(record["status"] == "complete-remote-verification") { "Incomplete remote recording must not enter the app: $file" }
            val source = record.map("source")
            val id = source.string("id")
            val person = (source["person_id"] as Number).toInt()
            require(ids.add(id) && people.add(person)) { "Duplicate reciter or recording identity in $file: $id, person=$person" }
            require(id == "mp3quran.${source["moshaf_id"]}" && Regex("mp3quran\\.\\d+").matches(id)) { "Recording ID does not match source set in $file" }
            val folder = source.string("folder")
            require(folder == "mp3quran-${source["moshaf_id"]}") { "Unexpected recording folder in $file: $folder" }
            val server = source.string("server")
            val rows = record.map("surahs")
            require(rows.keys == (1..114).map(Int::toString).toSet()) { "Remote recording needs exactly 114 verified original files: $file" }
            val without = mutableListOf<Int>()
            val qud = qudVoices[id]?.let { it as Map<*, *> }
            if (qud != null) qudUsed += id
            val rates = mutableSetOf<Int>()
            catalogue += "surah-reciter|$id|$folder"
            for (surah in 1..114) {
                val row = rows.map(surah.toString())
                val audioUrl = row.string("audio_url")
                require(audioUrl == "$server${pad(surah)}.mp3") { "Audio address differs from selected source in $file, surah=$surah" }
                val timesUrl = timingUrl(source, row, file, surah)
                val seconds = (row["seconds"] as Number).toDouble()
                require(seconds.isFinite() && seconds > 0) { "Uninspected audio duration in $file, surah=$surah" }
                rates += (row["bitrate"] as Number).toInt() / 1000
                // timing_rejected is the verdict of inspect_audio.py (no table, another count of rows, the table ends far from the end of the file, pauses that do not match). A rejected surah goes into
                // withoutTimes: the app plays it whole and its pack carries no table, a time is never guessed. About a quarter of all surahs are in these sets; the causes and the count (Catalogue/timing_gaps.py)
                // are in Project_Manag/Docs/Assets/Reciters/known_Issues.md, "A surah that plays whole".
                val fromQud = qud != null && surah !in qud.surahs("not_taken")
                val accepted = row["timing_rejected"] == null && !fromQud
                if (!accepted && !fromQud) without += surah
                // The evidence keeps the hashes it saw when the file was inspected; the app list holds sizes only, the recordings are MP3Quran's.
                catalogue += line(surah, row.long("bytes"), audioUrl, if (accepted) row.long("timing_bytes") else 0, if (accepted) timesUrl else "")
            }
            val rate = rates.sorted().let { if (it.size == 1) "\"${it.single()} kbps\"" else "bitrateBetween(${it.first()}, ${it.last()})" }
            // The name MP3Quran gives, unless the selection names the reciter as the app already did (Maher Al-Muaiqly, who came over from the Islamic Network on 2026-12-02).
            val name = (chosen["name"] as? String) ?: source.string("name")
            definitions += "        Reciter(${quoted(id)}, ${quoted(name)}, ${quoted(folder)}, AudioSource.MP3Quran,"
            definitions += "            ReciterDetails(${quoted(source.string("style"))}, { $rate }), AudioShape.PerSurah(setOf(${without.joinToString()})${qud?.let { ", ${qudVoice(it)}" } ?: ""})),"
        }
        require(qudVoices.keys == qudUsed) { "QUD's times are selected for voices the app does not have: ${qudVoices.keys - qudUsed}" }
        val code = (listOf(
            "package com.example.quran.core.audio.catalogue", "", "import com.example.quran.core.audio.*", "import com.example.quran.core.audio.timing.qud.QudVoice", "import com.example.quran.core.model.AyahRef", "",
            "// Generated from complete source-verification evidence. Existing IDs and order stay in Reciters.",
            "object ExpandedReciters {", "    val all: List<Reciter> = listOf(",
        ) + definitions + listOf("    )", "}")).joinToString("\n")
        val kotlin = kotlinDir.get().asFile
        kotlin.deleteRecursively()
        File(kotlin, "com/example/quran/core/audio/catalogue/ExpandedReciters.kt").apply { parentFile.mkdirs(); writeText(code + "\n") }
        val resources = resourcesDir.get().asFile
        resources.deleteRecursively()
        File(resources, "files/downloads/surah_recitations.txt").apply { parentFile.mkdirs(); writeText(catalogue.joinToString("\n", postfix = "\n")) }
    }

    private fun qudVoice(voice: Map<*, *>): String {
        // The places the owner heard where QUD left an ayah out ("4:92"): places only, the times stay QUD's and are read on the phone.
        val heard = (voice["heard"] as? List<*> ?: emptyList<Any>()).map { place ->
            val (surah, ayah) = (place as String).split(':').map(String::toInt)
            "AyahRef($surah, $ayah)"
        }
        return "QudVoice(${quoted(voice.string("recitation"))}, ${quoted(voice.string("addresses"))}, setOf(${voice.surahs("not_taken").joinToString()}), setOf(${voice.surahs("faulty").joinToString()}), setOf(${heard.joinToString()}))"
    }

    private fun timingUrl(source: Map<*, *>, row: Map<*, *>, file: File, surah: Int): String {
        require(source.containsKey("timing_id")) { "Source must explicitly declare its timing identity or absence in $file" }
        if (source["timing_id"] == null) {
            require(row.containsKey("timing_url") && row["timing_url"] == null &&
                row.containsKey("timing_sha256") && row["timing_sha256"] == null && row.long("timing_bytes") == 0L &&
                row.containsKey("timing_fit") && row["timing_fit"] == null &&
                (row["timing_rejected"] as? String)?.isNotBlank() == true) {
                "Untimed source must have explicit absent timing identities and an unavailable reason: $file, surah=$surah"
            }
            return ""
        }
        val read = requireNotNull(source["timing_id"] as? Int) { "Timing identity must be an integer in $file" }
        require(read > 0) { "Timing identity must be positive in $file" }
        val url = row.string("timing_url")
        require(url == "https://www.mp3quran.net/api/v3/ayat_timing?surah=$surah&read=$read") {
            "Timing address differs from selected source in $file, surah=$surah"
        }
        return url
    }

    private fun addHeldRaad(lines: MutableList<String>) {
        val sets = json(heldAudio.get().asFile).map("sets")
        val folder = "raad-kurdi-r1"
        val audio = sets.map("Audio/MP3Quran/$folder")
        val times = sets.map("Audio/MP3Quran/$folder-timings")
        val files = audio.map("files")
        val timingFiles = times.map("files")
        require(files.keys == (1..114).map { "${pad(it)}.mp3" }.toSet()) { "Held Raad recording must have all 114 original surahs" }
        lines += "surah-reciter|mp3quran.221|$folder"
        for (surah in 1..114) {
            val size = requireNotNull(files["${pad(surah)}.mp3"] as? Number) { "Held Raad audio entry is missing for surah $surah" }.toLong()
            val timingSize = requireNotNull(timingFiles["${pad(surah)}.json"] as? Number) { "Held Raad timing entry is missing for surah $surah" }.toLong()
            // Existing reviewed mismatch exceptions, preserved unchanged. They are the same two as Reciters.RaadAlKurdi's withoutTimes (his evidence is older than Verified/, so nothing generates them):
            // keep both lists equal, SurahRecitationPacks refuses a catalogue line that disagrees with the voice.
            val usable = surah !in setOf(23, 100)
            lines += line(surah, size, audio.string("source").replace("<SSS>", pad(surah)),
                if (usable) timingSize else 0, if (usable) times.string("source").replace("<surah>", surah.toString()) else "")
        }
    }

    private fun line(surah: Int, size: Long, url: String, timeSize: Long, timeUrl: String): String {
        require(size > 0) { "Invalid original audio identity: surah=$surah, bytes=$size" }
        require(url.startsWith("https://") && url.substringAfter("https://").substringBefore('/').endsWith(".mp3quran.net")) { "Unexpected original audio origin: $url" }
        require('|' !in url && '|' !in timeUrl) { "A catalogue URL contains its field separator" }
        require((timeSize == 0L && timeUrl.isEmpty()) || (timeSize > 0 && timeUrl.startsWith("https://www.mp3quran.net/api/v3/ayat_timing?"))) { "Incomplete timing identity: surah=$surah" }
        return "surah|$surah|$size|$url|$timeSize|$timeUrl"
    }

    private fun json(file: File): Map<*, *> = JsonSlurper().parse(file) as Map<*, *>
    private fun Map<*, *>.map(key: String): Map<*, *> = requireNotNull(this[key] as? Map<*, *>) { "Missing object '$key' in reciter evidence" }
    private fun Map<*, *>.string(key: String): String = requireNotNull(this[key] as? String) { "Missing string '$key' in reciter evidence" }
    private fun Map<*, *>.surahs(key: String): List<Int> = (requireNotNull(this[key] as? List<*>) { "Missing surahs '$key' in the selection of QUD's times" }).map { (it as Number).toInt() }
    private fun Map<*, *>.long(key: String): Long = (requireNotNull(this[key] as? Number) { "Missing number '$key' in reciter evidence" }).toLong()
    private fun pad(number: Int) = number.toString().padStart(3, '0')
    private fun quoted(value: String): String {
        require(value.isNotBlank() && '\n' !in value && '\r' !in value && '$' !in value && '|' !in value) { "Invalid reciter metadata string: $value" }
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
