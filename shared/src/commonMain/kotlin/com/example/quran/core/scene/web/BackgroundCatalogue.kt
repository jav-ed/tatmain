package com.example.quran.core.scene.web

import com.example.quran.core.audio.faces.ReciterFaces
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.language.words.LookScenesText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The CDN owns the filenames. No URL, path or executable content comes from a manifest field. */
internal object BackgroundCatalogue {
    const val BASE = "${ReciterFaces.ORIGIN}/adhan/backgrounds/"
    const val FOLDER = "Pictures/Adhan"
    const val DEFAULT = "background:aqsa"
    private val idPattern = Regex("[a-z][a-z0-9-]{0,40}")
    private val digest = Regex("[a-f0-9]{64}")
    private val names get() = mapOf("aqsa" to LookScenesText.aqsaSunset, "aqsa-blue" to LookScenesText.aqsaBlue)

    @Serializable
    private class Index(
        val schema: Int, @SerialName("made_utc") val made: String, @SerialName("made_by") val by: String,
        val pictures: Map<String, Frame>,
    )

    @Serializable
    private class Frame(
        val scene: String, val frame: String, val file: String, val sha256: String, val bytes: Long,
        val width: Int, val height: Int,
    ) {
        fun validate(id: String) {
            val suffix = when (frame) {
                "wide" -> ""
                "portrait" -> "-portrait"
                "preview" -> "-poster"
                else -> error("Unknown adhan background frame '$frame' for $id")
            }
            require(idPattern.matches(scene) && id == scene + suffix && digest.matches(sha256) &&
                file == sha256.take(12) + ".webp" && bytes in 30L..2_000_000L &&
                width in 1..4096 && height in 1..4096 && width * height <= 4_000_000 &&
                (if (frame == "portrait") height > width else width > height)) {
                "Invalid adhan background $id ($file, $bytes bytes, $width × $height)"
            }
        }

        // Check the actual dimensions before asking a platform decoder to allocate the bitmap.
        fun check(data: ByteArray) {
            fun size(at: Int) = (data[at].toInt() and 255) or ((data[at + 1].toInt() and 63) shl 8)
            if (data.size.toLong() != bytes || data.decodeToString(0, 4) != "RIFF" ||
                data.decodeToString(8, 16) != "WEBPVP8 " || size(26) != width || size(28) != height) {
                throw DownloadFailure.ChangedAtSource(file, "Expected a $width × $height WebP for $scene ($frame)")
            }
        }
    }

    fun parse(text: String): List<DownloadPack> {
        val index = Json.decodeFromString<Index>(text)
        val images = index.pictures
        require(index.schema == 1 && images.size in 2..120 && images.values.distinctBy { it.file }.size == images.size) {
            "Unexpected adhan background schema ${index.schema}, count ${images.size} or repeated file"
        }
        images.forEach { (id, frame) -> frame.validate(id) }
        return images.values.map { it.scene }.distinct().map { id ->
            // One choice works offline after rotation. Gallery posters belong to the web player only.
            val pair = listOf(id, "$id-portrait").map { key ->
                requireNotNull(images[key]?.takeIf { it.scene == id }) { "Missing adhan background frame $key" }
            }
            DownloadPack(
                "background:$id", AssetKind.Background, { names[id] ?: id.replace('-', ' ').replaceFirstChar { it.uppercase() } },
                { LookScenesText.portraitAndWide }, DataProvider.OurDrawings, License.PlayerArtwork,
                pair.map { PackFile(BASE + it.file, "$FOLDER/${it.file}", it.sha256, it.bytes) },
                thanked = emptyList(), check = { files -> pair.forEachIndexed { i, frame -> frame.check(files[i].bytes) } },
            )
        }.sortedBy { it.id != DEFAULT }
    }

    fun frame(pack: DownloadPack, portrait: Boolean): PackFile {
        require(pack.kind == AssetKind.Background && pack.files.size == 2) { "Invalid background pack ${pack.id}" }
        return pack.files[if (portrait) 1 else 0]
    }
}
