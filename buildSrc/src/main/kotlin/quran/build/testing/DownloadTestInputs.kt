package quran.build.testing

import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File
import java.io.Serializable
import java.security.MessageDigest

/** Actual download fixtures: bytes for reads/hashes, size inventory for the catalogue-wide size checks. */
abstract class DownloadTestInputs : ValueSource<DownloadTestInputs.State, DownloadTestInputs.Parameters> {
    interface Parameters : ValueSourceParameters {
        val assetsDirectory: DirectoryProperty
        val providerCopiesDirectory: DirectoryProperty
        val translations: RegularFileProperty
        val recitations: RegularFileProperty
        val inspectSizes: Property<Boolean>
    }

    data class State(val contentFiles: List<File>, val sizeInventory: String) : Serializable

    override fun obtain(): State {
        val roots = listOf(parameters.assetsDirectory.get().asFile, parameters.providerCopiesDirectory.get().asFile)
        val inspectSizes = parameters.inspectSizes.get()
        val contentFiles = linkedSetOf<File>()
        val sizes = MessageDigest.getInstance("SHA-256")

        fun observe(relative: String, content: Boolean) {
            // The assets folder and the provider copies hold different files, so a path is in exactly one of them.
            val holders = roots.map { File(it, relative) }.filter { it.exists() }
            if ((content || inspectSizes) && holders.size != 1) {
                throw GradleException("Test fixture $relative must be in exactly one of $roots, found in ${holders.size}. Restore the held copy with the fetch scripts; do not substitute data.")
            }
            val file = holders.singleOrNull() ?: return
            if ((content || inspectSizes) && !file.isFile) {
                throw GradleException("Test fixture is not a regular file: $file.")
            }
            if (content) contentFiles.add(file)
            if (inspectSizes) sizes.update("$relative|${file.length()}\n".toByteArray(Charsets.UTF_8))
        }

        val translations = parameters.translations.get().asFile
        translations.useLines { lines ->
            lines.filter { it.isNotEmpty() }.forEachIndexed { index, line ->
                val fields = line.split('|')
                if (fields.size != 8 || fields[0] !in setOf("translation", "quranenc") || !fields[1].matches(Regex("[a-zA-Z0-9_.-]+"))) {
                    throw GradleException("$translations:${index + 1}: expected an eight-field translation catalogue entry.")
                }
                // Tests also install translations outside the bundled subset, so the manifest alone is insufficient.
                // A text of QuranEnc is always bundled, so the import already watches it.
                if (fields[0] == "translation") observe("Translations/Tanzil/${fields[1]}.txt", content = true)
            }
        }

        val recitations = parameters.recitations.get().asFile
        var folder: String? = null
        recitations.useLines { lines ->
            lines.filter { it.isNotEmpty() }.forEachIndexed { index, line ->
                val fields = line.split('|')
                if (fields[0] == "reciter") {
                    if (fields.size != 4 || !fields[2].matches(Regex("[a-zA-Z0-9_.-]+"))) {
                        throw GradleException("$recitations:${index + 1}: expected a four-field reciter header with a folder name.")
                    }
                    folder = fields[2]
                } else {
                    if (folder == null || fields.size !in 3..4 || !fields[0].matches(Regex("[0-9]{6}"))) {
                        throw GradleException("$recitations:${index + 1}: expected an audio entry after a reciter header.")
                    }
                    // RecitationPacksTest hashes surah 112 for each reciter; RecitersFlowTest installs its Husary files.
                    // The other catalogue entries are checked for size, never read in full by these tests.
                    observe("Audio/AlQuranCloud/$folder/${fields[0]}.mp3", content = fields[0].startsWith("112"))
                }
            }
        }
        return State(contentFiles.toList(), sizes.digest().joinToString("") { "%02x".format(it) })
    }
}
