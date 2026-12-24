package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.security.MessageDigest

/**
 * Copies the Quran assets into the app's resources, and only after every file is proven unchanged.
 *
 * The assets (Quran text, translations, fonts) live in the Quran_Assets repo beside this one, a folder that its fetch scripts
 * (Code/ there) fill and make read-only. Its tracked Manifest/assets_manifest.json holds the
 * SHA-256 of each of them. This task refuses to build the app from a file that is missing, unknown to the
 * manifest, or different from its recorded hash. It never repairs anything: a mismatch means the Quran
 * text may have changed, and the owner must be told. Rule: Project_Manag/Docs/Decisions/quran_Text_Boundary.md
 *
 * Files are copied byte for byte (a copy under another name is still the same bytes). The target folder
 * is wiped first so a file removed from [imports] also disappears from the app.
 */
abstract class ImportQuranAssets : DefaultTask() {

    /** The assets folder outside git, normally ../02_Quran_Assets next to the repo folder. */
    @get:Input
    abstract val assetsDir: Property<String>

    /** The tracked manifest with the expected SHA-256 of every asset file. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    /**
     * The tracked list of what a reader can download from the original source (`download_catalog.txt`, written by `download_catalog.py`). The
     * app accepts a download only when its SHA-256 is the one named here, so every line is held against the manifest before it is shipped.
     */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val downloadCatalog: RegularFileProperty

    /**
     * The tracked list of the recitations a reader can download (`download_catalog_recitations.txt`, written by `recitation_catalog.py`) and the audio manifest
     * it is held against, the same promise as the translation list (see [RecitationCatalogCheck]).
     */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val recitationCatalog: RegularFileProperty

    /** The list the app reads about its translations: the lines of [downloadCatalog] with a release before them and the known mistakes after them (`Code/Translations/app_list.txt`). */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val translationList: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val audioManifest: RegularFileProperty

    /** The tracked list of the Quran text the app downloads by itself on its first start (`download_catalog_reading.txt`), held against the manifest like the lists above (see [ReadingCatalogCheck]). */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val readingCatalog: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val fontCatalog: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val fontSelection: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val adhanCatalog: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val adhanSelection: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val adhanEvidence: DirectoryProperty

    /** Our own HTTPS immutable publication, including the local Caddy simulation. Never an upstream origin or a network fallback. */
    @get:Input
    abstract val fontBaseUrl: Property<String>

    /** Source path inside the assets folder mapped to the target path inside the generated resources. */
    @get:Input
    abstract val imports: MapProperty<String, String>

    /** The source files themselves, so Gradle notices when one of them changes. They may be missing here. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val sourceFiles: ConfigurableFileCollection

    /** Root of the generated Compose resources (it holds `files/`, `font/` and so on). */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun import() {
        val expected = readExpectedHashes(manifest.get().asFile)
        val root = File(assetsDir.get())
        if (!root.isDirectory) {
            throw GradleException(
                "The Quran assets folder $root does not exist. Fetch the assets first: " +
                    "see the Quran_Assets repo, Project_Manag/Docs/Descr/inventory.md (its Code/fetch_tanzil.py and fetch_fonts.py), " +
                    "or point -Pquran.assets.dir at your copy."
            )
        }

        // Verify every file before touching the output, so a failed check never leaves a half-built folder.
        val verified = imports.get().map { (source, target) -> verifiedFile(root, source, expected) to target }

        checkReciterPictures(root, verified.map { it.second })

        val fonts = FontCatalogCheck.verified(fontCatalog.get().asFile, manifest.get().asFile, fontSelection.get().asFile, fontBaseUrl.get())

        val out = outputDir.get().asFile
        out.deleteRecursively()
        for ((file, target) in verified) {
            val destination = File(out, target)
            destination.parentFile.mkdirs()
            file.copyTo(destination)
        }
        val catalog = copyDownloadCatalog(out, readRecordedBytes(manifest.get().asFile))
        val translators = catalog.filter { it[0] == QURAN_ENC }.associate { it[1] to it[4] }
        TranslationIndexFile.write(File(out, TRANSLATIONS_DIR), imports.get().values.filter { it.startsWith(TRANSLATIONS_DIR) }.map { it.removePrefix(TRANSLATIONS_DIR) }, translators)
        File(out, "files/downloads/fonts.txt").apply { parentFile.mkdirs() }.writeBytes(fonts)
        File(out, "files/reciters/origin.txt").writeText(fontBaseUrl.get().trimEnd('/') + "\n")
        File(out, "files/downloads/adhan.txt").writeBytes(AdhanCatalogCheck.verified(
            adhanCatalog.get().asFile, manifest.get().asFile, adhanSelection.get().asFile, fontBaseUrl.get(),
        ))
        File(out, RECITATION_CATALOG_FILE).apply { parentFile.mkdirs() }
            .writeBytes(RecitationCatalogCheck.verified(recitationCatalog.get().asFile, audioManifest.get().asFile))
        File(out, READING_CATALOG_FILE).writeBytes(ReadingCatalogCheck.verified(readingCatalog.get().asFile, manifest.get().asFile))
        writeChecksums(out, verified.map { (file, target) -> target to sha256(file) })
    }

    /**
     * The list of the pictures of reciters and the pictures that ship must agree: a line without a picture would stop the app when that reciter is shown,
     * and a picture without a line would be shown without its credit, which the licences of Wikimedia Commons do not allow.
     */
    private fun checkReciterPictures(root: File, targets: List<String>) {
        val credits = File(root, "Images/Reciters/Portraits/credits.txt").readLines().filter { it.isNotEmpty() }.map { it.split('|') }
        val listed = credits.map { "files/reciters/${it[1]}" }.toSet()
        val shipped = targets.filter { it.startsWith("files/reciters/") && it.endsWith(".webp") }.toSet()
        if (listed != shipped) {
            throw GradleException(
                "The pictures of reciters do not agree with credits.txt. Listed without a picture in QuranAssetImports: ${listed - shipped}. " +
                    "Shipped without a credit line: ${shipped - listed}. Run fetch_reciter_pictures.py make and fix QuranAssetImports.",
            )
        }
    }

    /**
     * Ships the list of the translations next to the other files. It is copied as it is, after it is shown to hold every line of the download catalog and after each line is shown to name the size the manifest
     * records for that translation and a secure address: a list that could let the app accept another file than the one we hold is refused.
     * There is no hash in the list; the translations are not ours, so they are held by size.
     * A text of QuranEnc is listed only when the app ships it, because a downloaded one cannot be read yet. Returns the lines, cut into their fields.
     */
    private fun copyDownloadCatalog(out: File, recordedBytes: Map<String, String>): List<List<String>> {
        val file = downloadCatalog.get().asFile
        val lines = file.readText().lines().filter { it.isNotEmpty() }
        if (lines.isEmpty()) throw GradleException("$file lists nothing. Write it with download_catalog.py.")
        val entries = lines.map { it.split('|') }
        for (fields in entries) {
            if (fields.size != 8 || fields[0] !in setOf("translation", QURAN_ENC)) throw GradleException("$file: this line is not a translation entry: ${fields.joinToString("|")}")
            val held = if (fields[0] == QURAN_ENC) shippedAs("$TRANSLATIONS_DIR${fields[1]}.csv") else "Translations/Tanzil/${fields[1]}.txt"
            val recorded = recordedBytes[held]
                ?: throw GradleException("$file lists ${fields[1]}, which the manifest does not record. Run verify_assets.py and download_catalog.py.")
            if (fields[6] != recorded) throw GradleException("$file names another size for ${fields[1]} than the manifest. Run download_catalog.py, and tell the owner if the manifest changed.")
            if (!fields[7].startsWith("https://")) throw GradleException("$file: the address of ${fields[1]} is not https")
        }
        val list = translationList.get().asFile
        if (list.readText().lines().filter { it.isNotEmpty() && !it.startsWith("release|") && !it.startsWith("mistake|") } != lines) {
            throw GradleException("$list does not hold the lines of $file. Write it again with Code/Translations/app_list.py.")
        }
        File(out, TRANSLATION_LIST_FILE).apply { parentFile.mkdirs() }.writeBytes(list.readBytes())
        return entries
    }

    /** The file of the assets that ships as [target]. */
    private fun shippedAs(target: String): String = imports.get().entries.singleOrNull { it.value == target }?.key
        ?: throw GradleException("The download catalog lists a text of QuranEnc that the app does not ship as $target. Add it to QuranAssetImports or take it out of fetch_quran_enc.py.")

    /**
     * The fingerprint of every text file that ships, `path|sha256` per line with the path under `files/quran/`. The app reads its own
     * files at run time and compares them with these (feature SD8), so a copy that changed after the build is shown on screen.
     * The hashes are the ones the files just passed against the manifest, never typed by hand. Fonts are not listed: the page is about the text.
     */
    private fun writeChecksums(out: File, shipped: List<Pair<String, String>>) {
        val lines = shipped
            .filter { (target, _) -> target.startsWith(QURAN_DIR) && target != CHECKSUMS_FILE }
            .sortedBy { (target, _) -> target }
            .map { (target, hash) -> "${target.removePrefix(QURAN_DIR)}|$hash" }
        File(out, CHECKSUMS_FILE).writeText(lines.joinToString("\n", postfix = "\n"))
    }

    /**
     * Reads {"files": {"<path>": {"sha256": "..."}}} from the manifest. A manifest in another shape is an error. A file we neither host nor make (an
     * original our files are made from) is recorded without a hash, so it is not in the result: a shipped file without a hash then stops the build as unknown.
     */
    /** The size every record names, as text: the one check that holds for a file with a hash and for one without. */
    private fun readRecordedBytes(manifestFile: File): Map<String, String> {
        val parsed = JsonSlurper().parse(manifestFile) as Map<*, *>
        val files = parsed["files"] as? Map<*, *> ?: throw GradleException("$manifestFile has no \"files\" object")
        return files.entries.associate { (path, entry) ->
            val record = entry as? Map<*, *> ?: throw GradleException("$manifestFile: the record of $path is not an object")
            path as String to (record["bytes"]?.toString() ?: throw GradleException("$manifestFile: the record of $path has no size"))
        }
    }

    private fun readExpectedHashes(manifestFile: File): Map<String, String> {
        val parsed = JsonSlurper().parse(manifestFile) as Map<*, *>
        val files = parsed["files"] as? Map<*, *>
            ?: throw GradleException("$manifestFile has no \"files\" object")
        return files.entries.mapNotNull { (path, entry) ->
            val record = entry as? Map<*, *> ?: throw GradleException("$manifestFile: the record of $path is not an object")
            (record["sha256"] as? String)?.let { hash -> path as String to hash }
        }.toMap()
    }

    /** Returns the asset file after proving it exists, is recorded in the manifest and matches its hash. */
    private fun verifiedFile(root: File, source: String, expected: Map<String, String>): File {
        val recorded = expected[source]
            ?: throw GradleException("$source is not in the manifest. Record it with verify_assets.py adopt and tell the owner.")
        val file = File(root, source)
        if (!file.isFile) {
            throw GradleException("$file is missing. Fetch it again with the fetch scripts in the Quran_Assets repo (its Code/ folder).")
        }
        val actual = sha256(file)
        if (actual != recorded) {
            throw GradleException(
                "$file CHANGED: its SHA-256 is $actual but the manifest records $recorded. " +
                    "Do not edit or replace anything. Tell the owner."
            )
        }
        return file
    }

    private companion object {
        const val QURAN_DIR = "files/quran/"
        const val TRANSLATIONS_DIR = "files/quran/translations/"
        const val CHECKSUMS_FILE = "files/quran/checksums.txt"
        const val QURAN_ENC = "quranenc"
        const val TRANSLATION_LIST_FILE = "files/downloads/translations.txt"
        const val RECITATION_CATALOG_FILE = "files/downloads/recitations.txt"
        const val READING_CATALOG_FILE = "files/downloads/reading.txt"
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
