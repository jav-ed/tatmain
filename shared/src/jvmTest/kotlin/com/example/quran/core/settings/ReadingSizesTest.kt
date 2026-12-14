package com.example.quran.core.settings

import com.example.quran.core.settings.translation.AdditionalTranslationSizes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReadingSizesTest {
    @Test
    fun reversingAfterALimitRespondsOnTheFirstMoveAndKeepsHiddenOverrides() {
        val start = ReadingSizes(40f, 20f, AdditionalTranslationSizes(mapOf("shown" to 16f, "hidden" to 18f)))
        val ids = listOf("shown", "inherited")
        val largest = start.zoomed(ids, 3f)
        assertEquals(52f, largest.arabic)
        assertEquals(28f, largest.translation)
        val reversed = largest.zoomed(ids, 0.75f)
        assertEquals(39f, reversed.arabic)
        assertEquals(21f, reversed.translation)
        assertEquals(mapOf("shown" to 21f, "hidden" to 18f), reversed.additional.overrides)
        assertFailsWith<IllegalArgumentException> { start.zoomed(emptyList(), Float.NaN) }
    }
}
