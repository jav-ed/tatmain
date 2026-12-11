package com.example.quran.feature.reader.share

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** 9/10 benefit: metadata corruption must stop before a card can silently omit, reorder or miscredit imported lines. */
class PassageCardTest {
    @Test
    fun incompleteReorderedAndMixedSourceCardsAreRejected() {
        // Synthetic ASCII probes only. No Quran text or translation is generated for a test.
        val first = CardAyah(AyahRef(2, 34), "source probe A", CardTranslation("a", "Source A", "translation probe A"))
        val last = CardAyah(AyahRef(2, 35), "source probe B", CardTranslation("a", "Source A", "translation probe B"))
        val passage = SavedPassage(first.ref, last.ref)
        fun refuses(lines: List<CardAyah>, reason: String) {
            val failure = assertFailsWith<IllegalArgumentException> { CardContent("Al-Baqara $passage", passage, "a source", lines) }
            assertTrue(failure.message.orEmpty().contains(reason), "The contract failure must identify $reason without printing imported lines")
        }
        refuses(listOf(first), "needs 2 imported ayat")
        refuses(listOf(last, first), "out-of-order")
        refuses(listOf(first, last.copy(translation = CardTranslation("b", "Source B", "other probe"))), "one credited translation")
        refuses(listOf(first, last.copy(translation = null)), "one credited translation")
    }
}
