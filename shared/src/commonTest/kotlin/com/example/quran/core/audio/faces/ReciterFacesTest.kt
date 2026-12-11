package com.example.quran.core.audio.faces

import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.download.model.DataProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// The list of faces comes from our server at run time, so the app must refuse a list it cannot trust instead of showing a face without its source.
class ReciterFacesTest {
    private val sha = "0123456789ab" + "c".repeat(52)

    private fun list(file: String = "0123456789ab.webp", credit: String = "the Bayaan app", page: String = "https://github.com/thebayaan/Bayaan") = """
        {"schema": 1, "made_utc": "2026-12-02T00:00:00Z", "faces": [
         {"reciter": "mp3quran.265", "file": "$file", "sha256": "$sha", "bytes": 1200, "credit": "$credit", "page": "$page",
          "licence": "No licence stated", "changes": "Cut to a square around the face, resized and converted to WebP."}]}
    """.trimIndent()

    @Test
    fun aFaceBecomesACreditAndAFileOfTheOnePackFromOurServer() {
        val faces = ReciterFaces.parse(list())
        val pictures = ReciterPictures(emptyMap(), faceList = faces)
        val face = pictures.credits.getValue("mp3quran.265")
        assertEquals("the Bayaan app", face.author)
        assertEquals(ReciterFaces.PACK_ID, pictures.packFor(face)?.id)
        assertEquals("${ReciterFaces.ORIGIN}/reciters/faces/0123456789ab.webp", pictures.packFor(face)!!.files.single().url)
        // No per-reciter gallery pack is made for a face.
        assertEquals(listOf(ReciterFaces.PACK_ID), pictures.packs.map { it.id })
    }

    @Test
    fun aFaceFromTheTwoHolyMosquesBringsTheirDuaToThePack() {
        val pack = ReciterFaces.pack(ReciterFaces.parse(list(credit = "${DataProvider.TwoHolyMosques.displayName}, on X")))
        assertEquals(DataProvider.TwoHolyMosques, pack.alsoFrom)
    }

    @Test
    fun aListThatCannotBeTrustedIsRefusedWhole() {
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterFaces.parse(list(file = "ffffffffffff.webp")) }.message!!.contains("fingerprint"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterFaces.parse(list(page = "http://example.org")) }.message!!.contains("no source"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterFaces.parse(list(credit = "")) }.message!!.contains("no source"))
    }
}
