package com.example.quran.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the app says about each recording (A13) is only what a source states or what was measured, so a reciter without it must say so. */
class ReciterDetailsTest {
    @Test
    fun everyReciterSaysHowItsAudioIsEncoded() {
        Reciters.all.forEach { assertTrue(it.details.bitrate.isNotBlank(), "${it.name} has no bitrate") }
    }

    @Test
    fun theAlQuranCloudRecitationsStateNoRecitationBecauseTheirSourceDoesNot() {
        assertNull(Reciters.Alafasy.details.recitation)
        assertNull(Reciters.Husary.details.recitation)
        assertEquals("64 kbps", Reciters.Alafasy.details.bitrate)
        assertEquals("64 kbps", Reciters.Husary.details.bitrate)
    }

    @Test
    fun raadAlKurdiHasTheRecitationAsItsSourceNamesIt() {
        assertEquals("Rewayat Hafs A'n Assem - Murattal", Reciters.RaadAlKurdi.details.recitation)
    }
}
