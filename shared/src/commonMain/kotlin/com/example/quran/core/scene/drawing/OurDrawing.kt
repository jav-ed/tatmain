package com.example.quran.core.scene.drawing

import com.example.quran.core.audio.faces.ReciterFaces
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile

/**
 * The drawings of ours that the app downloads (owner, 2026-12-03: the town; 2026-12-04: more places for the adhan), each one small file ([Drawing]) on our public server beside the faces of
 * the reciters. A file is pinned here by its fingerprint, size and SHA-256, as Quran_Assets' `Code/Drawings/<id>.py` prints them: a remade drawing is a new file on the server and a new line
 * here, never a change under an old name. The picture that shows a drawing is [com.example.quran.core.scene.ScenePicture.drawing].
 */
enum class OurDrawing(val id: String, val title: String, fingerprint: String, sha256: String, bytes: Long) {
    Town("town", "Town", "c646fd184b66", "c646fd184b6629609a0a335a90a545d6676571ac859b205d633ddf7fbbf443fc", 7_374L),
    Valley("valley", "Valley", "9e7c03e7ee87", "9e7c03e7ee87be7cbb78b3a6b82a1615cf04a4c2e4a23e9273fa9d14e5bdab6c", 4_832L),
    Coast("coast", "By the sea", "9a92c06dd409", "9a92c06dd409202699491f3bc1384e1ed08fa40df06526fa8cb2838752e24195", 2_350L),
    Courtyard("courtyard", "Courtyard", "86010f0b9a1b", "86010f0b9a1b39c6654aca5bb389814b29b8332228a2a5dab8d8cfd2b6c06e15", 1_159L);

    val packId = "drawing:$id"
    val file = PackFile("${ReciterFaces.ORIGIN}/drawings/$id/$fingerprint.json", "Pictures/Drawings/$id.json", sha256 = sha256, bytes = bytes)
    val pack = DownloadPack(
        id = packId, kind = AssetKind.Drawing, title = "$title for the adhan", detail = "1 drawing",
        provider = DataProvider.OurDrawings, license = License.OurDrawings, files = listOf(file), thanked = emptyList(),
    )

    companion object {
        /** The drawing of a pack id, or a hard error: only our own drawings have the id `drawing:`. */
        fun ofPack(id: String): OurDrawing = entries.firstOrNull { it.packId == id } ?: error("No drawing of ours has the pack id '$id'; the drawings are ${entries.map { it.packId }}")
    }
}
