package quran.build

import org.gradle.api.GradleException
import java.io.File

/**
 * The app cannot list a resource folder, so the build writes index.txt next to the translations: one line per bundled translation,
 * `file|Language|Name|version`, read from what each file says about itself. The version is empty for Tanzil, whose files carry none.
 * The list of imports is the only place that decides which translations ship. A QuranEnc file does not name its translator, so [write] takes the names from the
 * download catalog, by the id of the text in the app.
 */
object TranslationIndexFile {
    fun write(folder: File, files: List<String>, quranEncTranslators: Map<String, String>) {
        val lines = files.sorted().map { name -> if (name.endsWith(".csv")) quranEnc(File(folder, name), quranEncTranslators) else tanzil(File(folder, name)) }
        File(folder, "index.txt").writeText(lines.joinToString("\n", postfix = "\n"))
    }

    /** `#  Language: English` in the footer. */
    private fun tanzil(file: File): String {
        val lines = file.readLines()
        return "${file.name}|${detail(file, lines, "Language")}|${detail(file, lines, "Name")}|"
    }

    /** `# Language: English` and `# Last update: 2026-12-09 15:13:22 (v1.0.22-csv.1)` in the head. */
    private fun quranEnc(file: File, translators: Map<String, String>): String {
        val head = file.useLines { it.take(HEAD_LINES).toList() }
        val update = detail(file, head, "Last update")
        val version = Regex("\\(v([\\d.]+)-csv").find(update)?.groupValues?.get(1) ?: throw GradleException("${file.name} names no version: $update")
        val id = file.name.removeSuffix(".csv")
        val translator = translators[id] ?: throw GradleException("The download catalog does not name the translator of $id. Add it to TEXTS in fetch_quran_enc.py and run download_catalog.py.")
        return "${file.name}|${detail(file, head, "Language")}|$translator|$version"
    }

    private fun detail(file: File, lines: List<String>, key: String): String =
        lines.firstNotNullOfOrNull { line -> Regex("#\\s+$key:\\s*(.*)").matchEntire(line)?.groupValues?.get(1) }
            ?: throw GradleException("Translation ${file.name} has no '$key' in its details")

    private const val HEAD_LINES = 12
}
