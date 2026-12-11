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

/** The result of checking every text file of the app: the version the Arabic text names for itself and one [FileCheck] per file. */
data class TextCheck(val version: String, val files: List<FileCheck>) {
    val allMatch: Boolean get() = files.all { it.matches }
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
 * `Tanzil Quran Text (Uthmani, Version 1.1)`). A file that names none stops the check, because the page must not show a made-up version.
 */
fun textVersion(arabicFile: String): String =
    arabicFile.lines().firstOrNull { it.startsWith("#") && it.contains("Tanzil Quran Text") }?.removePrefix("#")?.trim()
        ?: error("The Arabic text file does not name its version")

private const val SHA256_HEX_LENGTH = 64
