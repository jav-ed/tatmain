package com.example.quran.feature.prayer.call

import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class PrayerSoundChoiceTest {
    @Test
    fun matchingTheDefaultNeverLinksOrReplacesAnAssignment() = runBlocking {
        val voices = AdhanVoices.load()
        val primary = AdhanVoices.defaultVoice(AdhanVoices.DEFAULT_ID, voices)
        val other = voices.first { it.canBeDefault && it.id != primary.id }
        val installed = mapOf(primary.pack.id to PackState.Ready)
        val calls = CallSettings().withVoice(Prayer.FAJR, primary.id).withVoice(Prayer.ASR, primary.id)
        val fajr = calls.soundChoice(Prayer.FAJR, voices, installed)
        assertFalse(fajr.matchesDefault)
        assertTrue(calls.soundChoice(Prayer.ASR, voices, installed).matchesDefault)
        assertFalse(calls.soundChoice(Prayer.ASR, voices, emptyMap()).matchesDefault)
        assertEquals(primary.name, fajr.name)
        assertEquals(CallPageWords.FAJR_NOTE, fajr.note)
        assertNull(calls.soundChoice(Prayer.ASR, voices, installed).note)
        val changed = calls.copy(defaultVoiceId = other.id).soundChoice(Prayer.ASR, voices, installed)
        assertEquals(primary.name, changed.name)
        assertFalse(changed.matchesDefault)
        val missing = calls.soundChoice(Prayer.FAJR, voices, emptyMap())
        assertFalse(missing.matchesDefault)
        assertTrue(checkNotNull(missing.note).contains("Download"))
        assertTrue(checkNotNull(missing.note).contains(CallPageWords.FAJR_NOTE))
    }

    @Test
    fun alertsForARetiredVoiceStayVisibleUntilReplaced() {
        val notice = CallSettings().with(Prayer.DHUHR, CallKind.Notice)
        val retired = notice.copy(retiredChoices = setOf(Prayer.DHUHR))
        assertNotNull(retired.soundChoice(Prayer.DHUHR, null, null).note)
        assertEquals(SoundChoice("Quiet notice", false, null), notice.soundChoice(Prayer.DHUHR, null, null))
    }
}
