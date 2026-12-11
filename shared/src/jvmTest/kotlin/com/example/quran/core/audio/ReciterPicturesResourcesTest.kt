package com.example.quran.core.audio

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The pictures the build really shipped: the list reads, every picture is of a reciter of the app and decodes as the square it was made as. */
class ReciterPicturesResourcesTest {
    @Test
    fun everyShippedPictureIsOfAReciterOfTheAppAndDecodesAsASquare() = runBlocking {
        val pictures = ReciterPictures.load()
        assertTrue(pictures.credits.isNotEmpty(), "no picture of a reciter was shipped")
        for (credit in pictures.allCredits) {
            Reciters.byId(credit.reciterId)
            // Optional originals are not packaged bitmaps. Their hashes/paths must still resolve to a real pack.
            if (credit.optional) {
                val pack = checkNotNull(pictures.packOf(credit.reciterId))
                assertTrue(pack.files.any { it.path.endsWith("/${credit.file}") && it.sha256 == credit.sha256 && it.bytes == credit.bytes })
                continue
            }
            val bitmap = pictures.bitmap(credit)
            assertEquals(bitmap.width, bitmap.height, "the picture of ${credit.reciterId} is not a square")
            assertTrue(bitmap.width >= 256, "the picture of ${credit.reciterId} is only ${bitmap.width} pixels wide")
        }
    }
}
