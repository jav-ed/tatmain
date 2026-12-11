package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import java.io.File

/**
 * Holds the list of the recitations a reader can download (`download_catalog_recitations.txt`, written by `recitation_catalog.py`) against the audio
 * manifest before it is shipped, the same promise the translation list has: the app accepts a downloaded file only when its size is the one the list
 * names, so a list that names another size than the one we hold is refused. There is no hash, the recordings are the providers'. It checks every line,
 * never repairs one.
 */
internal object RecitationCatalogCheck {
    private const val SET_PREFIX = "Audio/AlQuranCloud/"
    private const val NUMBER_PLACE = "<number of the ayah in the whole Quran>"
    private const val AYAHS_IN_THE_QURAN = 6236

    /** Returns the bytes of the list to ship, after every block and every line was shown to be in the audio manifest. */
    fun verified(catalog: File, audioManifest: File): ByteArray {
        val sets = (JsonSlurper().parse(audioManifest) as Map<*, *>)["sets"] as? Map<*, *>
            ?: throw GradleException("$audioManifest has no \"sets\" object")
        val lines = catalog.readText().lines().filter { it.isNotEmpty() }
        if (lines.isEmpty()) throw GradleException("$catalog lists nothing. Write it with download_catalog.py.")

        var index = 0
        var blocks = 0
        while (index < lines.size) {
            val header = lines[index].split('|')
            if (header.size != 4 || header[0] != "reciter") throw GradleException("$catalog: this line is not the start of a reciter: ${lines[index]}")
            val (_, id, folder, address) = header
            if (!address.startsWith("https://") || "{n}" !in address) throw GradleException("$catalog: the address of $id is not https with {n}: $address")
            val set = sets["$SET_PREFIX$folder"] as? Map<*, *>
                ?: throw GradleException("$catalog lists $folder, which the audio manifest does not record. Run verify_assets.py and download_catalog.py.")
            if (set["source"] != address.replace("{n}", NUMBER_PLACE)) throw GradleException("$catalog: the address of $id is not the source the audio manifest records for $folder")
            val files = set["files"] as? Map<*, *> ?: throw GradleException("$audioManifest: $folder has no files")
            val rows = lines.subList(index + 1, minOf(index + 1 + AYAHS_IN_THE_QURAN, lines.size))
            if (rows.size != AYAHS_IN_THE_QURAN || files.size != AYAHS_IN_THE_QURAN) {
                throw GradleException("$catalog: $id has ${rows.size} lines and the manifest ${files.size} files, a recitation per ayah has $AYAHS_IN_THE_QURAN")
            }
            val elsewhere = set["elsewhere"] as? Map<*, *> ?: emptyMap<Any?, Any?>()
            rows.forEachIndexed { position, row -> checkRow(catalog, id, row, position + 1, files, elsewhere) }
            index += 1 + AYAHS_IN_THE_QURAN
            blocks++
        }
        if (blocks == 0) throw GradleException("$catalog lists no reciter")
        return catalog.readBytes()
    }

    /** [elsewhere] is what the manifest records for the files another provider gave: the line of such a file carries that address as its fourth field, and no other line does. */
    private fun checkRow(catalog: File, id: String, row: String, expectedNumber: Int, files: Map<*, *>, elsewhere: Map<*, *>) {
        val fields = row.split('|')
        if (fields.size != 3 && fields.size != 4) throw GradleException("$catalog: $id: this line is not a file entry: $row")
        val (name, number, bytes) = fields
        val own = fields.getOrNull(3)
        val recordedAddress = elsewhere["$name.mp3"]
        if (own != recordedAddress) {
            throw GradleException("$catalog: $id: $name has the address $own, the audio manifest records $recordedAddress for it. Run download_catalog.py.")
        }
        if (number != expectedNumber.toString()) throw GradleException("$catalog: $id: $name is number $number, the line is at place $expectedNumber")
        val recorded = files["$name.mp3"] ?: throw GradleException("$catalog: $id: $name.mp3 is not in the audio manifest")
        if (recorded.toString() != bytes) {
            throw GradleException("$catalog names another size for $id $name than the audio manifest. Run download_catalog.py, and tell the owner if the manifest changed.")
        }
    }
}
