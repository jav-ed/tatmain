package com.example.quran.core.scene.painted

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.ContentCheck
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.scene.ScenePicture

/** The pack id of a painted landscape; only these packs begin with `landscape:`. */
val PaintedLandscape.packId: String get() = "landscape:$id"

/** The painting and its guide, if it has one, in the order the shader binds them (units 0 and 1). */
val PaintedLandscape.files get() = listOfNotNull(painting, guide)

/**
 * A painted landscape as the reader downloads it, or null for one drawn by its shader alone (Ebru), which is in the app: one of our drawings to the reader (same kind, provider and licence as the drawn places), titled as
 * its picture is. Both images are checked for their exact size before anything is placed, so a wrong file never reaches the decoder or the shader.
 */
val PaintedLandscape.pack: DownloadPack? get() = PACKS[this]

private val PACKS: Map<PaintedLandscape, DownloadPack> by lazy {
    PaintedLandscape.entries.filter { it.painting != null }.associateWith { landscape ->
        val picture = ScenePicture.entries.singleOrNull { it.painted == landscape }
            ?: error("The painted landscape '${landscape.id}' has no picture in ScenePicture; give it one or drop it from Quran_Resources' selection")
        DownloadPack(
            id = landscape.packId, kind = AssetKind.Background, titleWords = { picture.label }, detailWords = { LookScenesText.onePainting },
            provider = DataProvider.OurDrawings, license = License.OurDrawings, files = landscape.files, thanked = emptyList(),
            check = ContentCheck { staged -> staged.forEach { webpSize(it.bytes, it.path, landscape.width, landscape.height) } },
        )
    }
}

// The size in a simple WebP's header, lossy (VP8) or lossless (VP8L), as Quran_Resources' cwebp writes them: no extended header, no alpha.
private fun webpSize(data: ByteArray, path: String, width: Int, height: Int) {
    fun byte(at: Int) = data[at].toInt() and 255
    fun fail(why: String): Nothing = throw DownloadFailure.ChangedAtSource(path.substringAfterLast('/'), "Expected a $width × $height WebP: $why")
    if (data.size < 30 || data.decodeToString(0, 4) != "RIFF" || data.decodeToString(8, 12) != "WEBP") fail("not a WebP file")
    val (w, h) = when (data.decodeToString(12, 16)) {
        "VP8 " -> (byte(26) or (byte(27) and 63 shl 8)) to (byte(28) or (byte(29) and 63 shl 8))
        "VP8L" -> {
            val bits = byte(21) or (byte(22) shl 8) or (byte(23) shl 16) or (byte(24) shl 24)
            ((bits and 0x3FFF) + 1) to ((bits ushr 14 and 0x3FFF) + 1)
        }
        else -> fail("its first chunk is '${data.decodeToString(12, 16)}'")
    }
    if (w != width || h != height) fail("it is $w × $h")
}
