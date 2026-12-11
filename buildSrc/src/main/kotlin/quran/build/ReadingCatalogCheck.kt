package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import java.io.File

/**
 * Holds the list of the Quran text the app downloads by itself on its first start (`download_catalog_reading.txt`, written by `download_catalog.py`) against the
 * manifest before it is shipped: the same two files in the same order, each with the size and the https address the manifest records for it. The size is only a guess
 * for the progress bar in the app (Tanzil makes the text on request and may change it), but a list that names another file than the one we hold is refused here.
 * It checks every line, never repairs one.
 */
internal object ReadingCatalogCheck {
    private val NAMES = listOf("quran-uthmani.txt", "quran-simple-clean.txt")
    private const val FOLDER = "Text/Tanzil/"

    /** Returns the bytes of the list to ship, after every line was shown to agree with the manifest. */
    fun verified(catalog: File, manifest: File): ByteArray {
        val files = (JsonSlurper().parse(manifest) as Map<*, *>)["files"] as? Map<*, *> ?: throw GradleException("$manifest has no \"files\" object")
        val lines = catalog.readText().lines().filter { it.isNotEmpty() }
        val named = lines.map { it.split('|').getOrNull(1) }
        if (named != NAMES) throw GradleException("$catalog must list exactly $NAMES in this order, it lists $named. Write it with download_catalog.py.")
        for (line in lines) {
            val fields = line.split('|')
            if (fields.size != 4 || fields[0] != "reading") throw GradleException("$catalog: this line is not a reading entry: $line")
            val record = files["$FOLDER${fields[1]}"] as? Map<*, *>
                ?: throw GradleException("$catalog lists ${fields[1]}, which the manifest does not record. Run verify_assets.py and download_catalog.py.")
            if (fields[2] != record["bytes"]?.toString()) throw GradleException("$catalog names another size for ${fields[1]} than the manifest. Run download_catalog.py, and tell the owner if the manifest changed.")
            if (fields[3] != record["url"]) throw GradleException("$catalog names another address for ${fields[1]} than the manifest. Run download_catalog.py.")
            if (!fields[3].startsWith("https://")) throw GradleException("$catalog: the address of ${fields[1]} is not https")
        }
        return catalog.readBytes()
    }
}
