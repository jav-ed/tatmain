package com.example.quran.core.data

import okio.ByteString.Companion.toByteString

/**
 * One text file of the app measured against the fingerprint (SHA-256) the build recorded for it (feature SD8).
 * [path] is the file's place under files/quran/ in the app's resources, [recorded] is what the build wrote down when it had
 * proved the file against the checksum manifest, [actual] is what the file in the app gives now.
 */
data class FileCheck(val path: String, val recorded: String, val actual: String) {
    val matches: Boolean get() = recorded == actual
}

/**
 * What the check found about Arabic (Quran), the downloaded files the reader is shown. Their shape is looked at and not their letters: Tanzil may correct its text, so no fingerprint of it
 * is kept (Project_Manag/Docs/First_Run).
 */
sealed interface ArabicCheck {
    /** Every surah with its number of ayat, and the notice of Tanzil. [version] is the name the file gives itself, null when its notice no longer has that line. */
    data class Whole(val version: String?) : ArabicCheck

    /** The files on the phone are not what was added to the app. */
    data class Broken(val found: FileFault) : ArabicCheck

    data object NotOnPhone : ArabicCheck
}

/** The result of the check: [arabic] for the downloaded text and one [FileCheck] for each text file that came inside the app. */
data class TextCheck(val arabic: ArabicCheck, val files: List<FileCheck>) {
    val allMatch: Boolean get() = files.all { it.matches }
    val passes: Boolean get() = allMatch && arabic !is ArabicCheck.Broken
}

/** The fingerprint of these bytes as 64 lower-case hex digits. */
fun sha256Hex(bytes: ByteArray): String = bytes.toByteString().sha256().hex()

/** Reads the list the build writes, one `path|sha256` per line. A line in another shape is broken data and stops the check. */
fun parseChecksums(text: String): List<Pair<String, String>> = text.lines().filter { it.isNotEmpty() }.map { line ->
    val parts = line.split('|')
    require(parts.size == 2 && parts[1].length == SHA256_HEX_LENGTH) { "A checksum line is not path|sha256: $line" }
    parts[0] to parts[1]
}

/**
 * The version the Arabic text file names for itself, taken from its closing comment block (a line like
 * `Tanzil Quran Text (Uthmani, Version 1.1)`). The file is Tanzil's and may change, so a missing line is no fault of it: the page then names no version.
 */
fun textVersion(arabicFile: String): String? =
    arabicFile.lines().firstOrNull { it.startsWith("#") && it.contains("Tanzil Quran Text") }?.removePrefix("#")?.trim()

private const val SHA256_HEX_LENGTH = 64
