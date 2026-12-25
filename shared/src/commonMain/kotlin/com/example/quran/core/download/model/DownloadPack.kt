package com.example.quran.core.download.model

import kotlinx.serialization.Serializable

/** The kinds of thing a reader can download. A new kind is a catalog written by a script, a reader of it like [com.example.quran.core.download.kinds.TranslationPacks], and a row here. */
@Serializable
enum class AssetKind(val label: String, val plural: String, val useWords: String?) {
    /** [useWords] is the one thing the reader does with a pack of the kind when it has arrived, or null when there is nothing to do with it. */
    Translation("Translation", "Translations", useWords = "Read with it"),

    /** Recordings of one reciter, grouped by surah or juz, in the folder the player reads. The reciter pages list them. */
    Recitation("Recitation", "Recitations", useWords = "Listen with it"),

    /** A translation read aloud (core/audio/spoken), by language. Never listed among the recitations: it reads what a translator wrote. */
    SpokenTranslation("Translation read aloud", "Translations read aloud", useWords = "Listen with it"),

    /** Plain Latin faces carry OFL notices; they do not receive app thanks or a du'a (owner, 2026-10-11). */
    Font("Font", "Fonts", useWords = "Choose where to use it"),

    Adhan("Adhan", "Adhan voices", useWords = null),

    Picture("Photograph", "Photographs", useWords = "View photographs"),

    /**
     * The backgrounds of the home and the adhan, one list since 2026-12-18 (owner): our paintings (ids landscape:…) and the website's backgrounds (ids background:…). The drawings
     * that had a kind of their own left the app the same day.
     */
    Background("Background", "Backgrounds", useWords = "Choose it as a background"),

    /** The Arabic text and the text the search looks in, from Tanzil. The app installs it by itself on the first start (Project_Manag/Docs/First_Run) and keeps it while it reads. */
    QuranText("Arabic (Quran)", "Arabic (Quran)", useWords = null);

    /** Recordings the player plays: it stops before they are removed. */
    val isRecording: Boolean get() = this == Recitation || this == SpokenTranslation
}

/**
 * One file of a pack: where it comes from, where it lands, and the bytes it must have. [path] is relative to the root of the app's files.
 * [bytes] always comes from the catalog; a file of another size is not installed. [sha256] is there for what we host or make, where we stand
 * behind the exact bytes (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`). It is null for what another provider serves and may change
 * without telling us: such a file is held by its size, and its pack checks the content in its own way.
 * A provider that makes the file on request (Tanzil's Quran text) gives no length that stays the same: with [sizeIsHint] the [bytes] are only a guess
 * for the progress bar and the room check, and the pack's [DownloadPack.check] is the only judge of what arrives.
 * With [olderStays] an earlier version on the phone stays in use when the catalog names a newer one, until the reader takes that one (owner, 2026-12-24): [bytes] then holds only for what arrives,
 * and the receipt says how big the held one is.
 */
class PackFile(val url: String, val path: String, val sha256: String?, val bytes: Long, val sizeIsHint: Boolean = false, val olderStays: Boolean = false) {
    /** The size on the phone may differ from the catalog's; then only the receipt knows it. */
    val sizeFromReceipt: Boolean get() = sizeIsHint || olderStays

    init {
        require(url.startsWith("https://")) { "A download address must be https: $url" }
        require(sha256 == null || sha256.length == SHA256_HEX_LENGTH) { "A SHA-256 has 64 hex characters: $sha256" }
        require(!path.startsWith("/") && ".." !in path) { "A path inside the app's files must be relative and stay inside: $path" }
        require(!olderStays || sha256 == null) { "A file with a hash is held against it, so an older one cannot stay: $path" }
        require(!sizeIsHint || sha256 == null) { "A file whose size is only a hint cannot carry a hash: $path" }
    }
}

/**
 * Something the reader can download, as the screens and the installer see it. Nothing in here knows what kind it is: translations,
 * recitations, pictures and adhan voices are all a pack. [by] is who made it when that is known (the translator, the reciter), [thanked] is
 * who the app thanks after the download. [alsoFrom] is the provider that gave a few files of the pack when the [provider] could not (a recitation with
 * a few ayat from another site; none today): the screens say it and thank it too.
 */
class DownloadPack(
    val id: String,
    val kind: AssetKind,
    val title: String,
    val detail: String,
    val provider: DataProvider,
    val license: License,
    val files: List<PackFile>,
    val by: String? = null,
    val thanked: List<String> = listOf(provider.displayName),
    val alsoFrom: DataProvider? = null,
    /** Which version the catalog names, in the words of its publisher, for a kind that has versions. */
    val version: String? = null,
    /** What the installer reads in the fetched files before it places anything (see [ContentCheck]). */
    val check: ContentCheck? = null,
) {
    init {
        require(files.isNotEmpty()) { "A pack has at least one file: $id" }
        require(check != null || files.none { it.sizeIsHint }) { "A pack with a file of unknown size needs a content check, nothing else would judge what arrives: $id" }
    }

    // A pack is fixed when the catalogue is read. Transfer callbacks need the total on every chunk.
    val bytes: Long = files.sumOf { it.bytes }

    /** The name of the folder that holds this pack while it is not finished. */
    val stagingName: String = id.map { if (it.isLetterOrDigit() || it == '.' || it == '-') it else '_' }.joinToString("")
}

private const val SHA256_HEX_LENGTH = 64

/** Storage belongs to file identities, not the number of requested groups that reference them. */
fun Iterable<DownloadPack>.uniqueBytes(): Long {
    val files = mutableMapOf<String, PackFile>()
    for (pack in this) for (file in pack.files) {
        val previous = files[file.path]
        require(previous == null || (previous.sha256 == file.sha256 && previous.bytes == file.bytes)) { "Conflicting download sizes/hashes for shared path ${file.path}" }
        if (previous == null) files[file.path] = file
    }
    return files.values.sumOf { it.bytes }
}
