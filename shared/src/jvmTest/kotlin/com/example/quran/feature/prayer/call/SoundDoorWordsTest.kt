package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.model.Prayer
import kotlin.test.Test
import kotlin.test.assertEquals

/** Sound selection and permission recovery have separate targets, even when another prayer is blocked. */
class SoundDoorWordsTest {
    private fun door(kind: CallKind, voice: String? = null, ready: Boolean = true) =
        CallPageWords.soundDoor(Prayer.MAGHRIB, kind, voice, ready)

    @Test
    fun soundDoorAlwaysDescribesItsOwnSelection() {
        assertEquals(CallPageWords.SoundDoorWords("Sound for Maghrib", "Off", "Hear and choose"), door(CallKind.Off))
        assertEquals(CallPageWords.SoundDoorWords("Sound for Maghrib", "Quiet notice", "Change"), door(CallKind.Notice))
        assertEquals("Adam-synagda", door(CallKind.Adhan, "Adam-synagda").state)
    }

    @Test
    fun aVoiceIsNamedOnceTheCatalogueHasSaidItAndReportedMissingWhereItsRecordingIsGone() {
        assertEquals(CallPageWords.LOADING_VOICE, door(CallKind.Adhan, voice = null).state)
        assertEquals("Adam-synagda", door(CallKind.Adhan, voice = "Adam-synagda").state)
        assertEquals("Adam-synagda is not on this phone", door(CallKind.Adhan, voice = "Adam-synagda", ready = false).state)
    }
}
