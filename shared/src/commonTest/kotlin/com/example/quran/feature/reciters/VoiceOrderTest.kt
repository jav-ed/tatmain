package com.example.quran.feature.reciters

import com.example.quran.core.audio.Reciters
import com.example.quran.feature.reciters.faces.named
import com.example.quran.feature.reciters.faces.voiceOrder
import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceOrderTest {
    // The reader's own voice is always one tap away, a hearing does not count as a recitation on the phone, and no voice is lost or shown twice.
    @Test
    fun theReadersVoiceIsFirstThenThoseWithAFaceThenThoseWithAMark() {
        val all = listOf(Reciters.Husary, Reciters.Sudais, Reciters.Shuraim, Reciters.Ajamy)
        val order = voiceOrder(all, Reciters.Ajamy.id, { if (it == Reciters.Shuraim) 114 else 1 }, { it != Reciters.Husary })
        assertEquals(listOf(Reciters.Shuraim), order.here)
        assertEquals(listOf(Reciters.Ajamy, Reciters.Sudais, Reciters.Husary), order.others)
        assertEquals(listOf(Reciters.Sudais), all.named("  sudais abdul "))
    }
    // A phone that holds only the reader's own voice has no section for it: the stage shows that voice already.
    @Test
    fun theReadersOwnVoiceAloneMakesNoSectionOfThePhone() {
        val order = voiceOrder(listOf(Reciters.Husary, Reciters.Ajamy), Reciters.Ajamy.id, { if (it == Reciters.Ajamy) 110 else 0 }, { true })
        assertEquals(emptyList(), order.here)
        assertEquals(listOf(Reciters.Ajamy, Reciters.Husary), order.others)
    }
}
