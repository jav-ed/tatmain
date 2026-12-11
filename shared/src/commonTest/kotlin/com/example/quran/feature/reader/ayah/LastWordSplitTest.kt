package com.example.quran.feature.reader.ayah

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Made-up ASCII stand-ins for the text. The real text is checked for every ayah in the jvmTest. */
class LastWordSplitTest {
    @Test
    fun theLastWordIsCutOffAndTheSpaceStaysWithTheHead() {
        val split = splitBeforeLastWord("first second third")!!
        assertEquals("first second ", split.head)
        assertEquals("third", split.tail)
    }

    @Test
    fun oneWordHasNoPlaceToCut() {
        assertNull(splitBeforeLastWord("single"))
    }

    @Test
    fun textThatEndsWithASpaceIsNotCut() {
        assertNull(splitBeforeLastWord("ends with space "))
    }
}
