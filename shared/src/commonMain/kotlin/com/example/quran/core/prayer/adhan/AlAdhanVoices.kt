package com.example.quran.core.prayer.adhan

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer

/**
 * The adhan voices the reader downloads straight from AlAdhan, read from `files/downloads/adhan_aladhan.txt` (its head says the format). Unlike the voices we host, these carry no
 * hash: we neither host nor make them, so each file is held by its exact size (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`).
 */
object AlAdhanVoices {
    const val FILE = "files/downloads/adhan_aladhan.txt"
    const val PAGE = "https://aladhan.com/download-adhans"
    private const val ORIGIN = "https://cdn.aladhan.com/audio/adhans/"

    fun parse(text: String): List<AdhanVoice> {
        val ids = mutableSetOf<String>()
        return text.lineSequence().filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
            val f = line.split('|')
            require(f.size == 9 && f[0].matches(Regex("aladhan-[a-z0-9-]+")) && ids.add(f[0])) { "Malformed/duplicate AlAdhan voice: $line" }
            require(f[1].isNotBlank() && f[2].isNotBlank() && f[3].isNotBlank()) { "AlAdhan voice ${f[0]} needs its name, muezzin and title" }
            require(f[4].startsWith(ORIGIN) && f[4].endsWith(".mp3")) { "AlAdhan voice ${f[0]} must come from $ORIGIN, not ${f[4]}" }
            val bytes = f[5].toLongOrNull()
            require(bytes != null && bytes in 1..8_000_000) { "AlAdhan voice ${f[0]} has an invalid or unbounded size '${f[5]}'" }
            val duration = f[6].toIntOrNull()
            val start = f[7].toIntOrNull()
            require(start != null && start in 0..60_000) { "AlAdhan voice ${f[0]} has an invalid playback start '${f[7]}'" }
            require(duration != null && duration in 1_000..600_000 && duration > start) { "AlAdhan voice ${f[0]} has an invalid length '${f[6]}' (whole milliseconds, longer than its start)" }
            val prayers = f[8].split(',').map { name -> Prayer.entries.firstOrNull { it.name == name } ?: error("AlAdhan voice ${f[0]} has an unknown prayer '$name'") }
            require(prayers.isNotEmpty() && prayers.distinct() == prayers && prayers.all { it in CallSettings.CALLED }) { "AlAdhan voice ${f[0]} has duplicate or unsupported prayers '${f[8]}'" }
            val purpose = prayers.map { it.name.lowercase().replaceFirstChar { initial -> initial.uppercase() } }.joinedWithAnd()
            val pack = DownloadPack("adhan:${f[0]}", AssetKind.Adhan, f[1], purpose, DataProvider.AlAdhan, License.AlAdhan,
                listOf(PackFile(f[4], "Downloads/adhan/${f[0]}.mp3", sha256 = null, bytes = bytes)), by = f[2],
                thanked = listOf(DataProvider.AlAdhan.displayName, f[2]))
            AdhanVoice(f[0], f[1], f[2], PAGE, pack, start, prayers.toSet(), f[3], notice(start), duration)
        }.toList().also { require(it.isNotEmpty()) { "The AlAdhan list contains no voices" } }
    }

    private fun notice(start: Int): String = if (start == 0) "Downloaded unchanged from AlAdhan; playback starts at its beginning." else
        "Downloaded unchanged from AlAdhan; playback begins ${start / 1000.0} seconds in, after the silence the file opens with."
}
