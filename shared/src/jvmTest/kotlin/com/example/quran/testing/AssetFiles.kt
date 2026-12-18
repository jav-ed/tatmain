package com.example.quran.testing

import java.io.File

/**
 * The real files the tests read. Two folders hold them: the assets folder (what the app ships and what we host) and the provider copies
 * (what other providers serve: the recitations, the translations readers download, the files held for study). A path means the same in
 * both, and a file is in exactly one of them, so a path that is in neither or in both is a broken setup and stops the test.
 * The Gradle build passes both folders as the system properties quran.assets.dir and quran.providerCopies.dir.
 */
object AssetFiles {
    private val roots: List<File> = listOf("quran.assets.dir", "quran.providerCopies.dir").map { property ->
        File(requireNotNull(System.getProperty(property)) { "The test needs the system property $property, set by the Gradle build." })
    }

    fun file(relative: String): File {
        val holders = roots.map { File(it, relative) }.filter { it.exists() }
        check(holders.size == 1) { "$relative must be in exactly one of $roots, found in ${holders.size}. Fetch it with the scripts in Quran_Resources (Code/)." }
        return holders.single()
    }

    fun text(relative: String): String = file(relative).readBytes().decodeToString(throwOnInvalidSequence = true)
}
