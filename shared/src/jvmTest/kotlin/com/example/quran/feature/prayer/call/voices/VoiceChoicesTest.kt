package com.example.quran.feature.prayer.call.voices

import com.example.quran.core.design.components.controls.PlayRingState
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Benefit 8/10: these decide which recording a prayer plays at its time. "All" must never reach a prayer the voice is not reviewed for, one press must never replace a choice the reader has not
 * seen, and a voice that is not on the phone must never be offered as something to play. The screens that draw them are walked in the offscreen flows of the folder `Adhan_Voices`.
 */
class VoiceChoicesTest {
    private fun voice(id: String, prayers: String): AdhanVoice = AdhanVoices.parse(
        listOf(id, "Voice $id", "CC0", "Audio/Adhan/$id.ogg", "a".repeat(64), "1000000", "https://assets.example.invalid/objects/${"a".repeat(64)}/$id.ogg",
            "objects/${"a".repeat(64)}/$id.ogg", "https://commons.wikimedia.org/wiki/File:Example", "Example author", "0", prayers,
            "Example original title", "Example processing notice", "150000").joinToString("|"),
    ).single()

    private val fajrOnly = voice("fajr-voice", "FAJR")
    private val day = voice("day-voice", "DHUHR,ASR,MAGHRIB,ISHA")
    private val voices = listOf(fajrOnly, day)

    @Test
    fun aVoiceFitsOnlyThePrayersItIsReviewedForInTheOrderOfTheDay() {
        assertEquals(listOf(Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), day.fits())
        assertEquals(listOf(Prayer.FAJR), fajrOnly.fits())
    }

    @Test
    fun oneForAllMeansAllItFitsAndLeavesTheOtherPrayersAsTheyAre() {
        val before = CallSettings().withVoice(Prayer.FAJR, "fajr-voice").with(Prayer.ASR, CallKind.Notice)
        val after = before.useVoice(day, day.fits())
        assertEquals(day.fits(), after.usingVoice(day))
        assertEquals(listOf(Prayer.FAJR), after.usingVoice(fajrOnly))
        assertEquals(CallKind.Adhan, after.kindOf(Prayer.ASR))
    }

    @Test
    fun aVoiceIsNeverUsedForAPrayerItIsNotReviewedForNorForNoPrayerAtAll() {
        assertFailsWith<IllegalArgumentException> { CallSettings().useVoice(fajrOnly, listOf(Prayer.DHUHR)) }
        assertFailsWith<IllegalArgumentException> { CallSettings().useVoice(day, listOf(Prayer.DHUHR, Prayer.FAJR)) }
        assertFailsWith<IllegalArgumentException> { CallSettings().useVoice(day, emptyList()) }
    }

    @Test
    fun theBarOffersOnePressOnlyForAPrayerInFrontOfTheReaderThatTheVoiceFits() {
        val nothing = CallSettings()
        assertEquals(BarUse.Offer(Prayer.MAGHRIB), barUse(day, Prayer.MAGHRIB, nothing))
        assertEquals(BarUse.Ask, barUse(day, Prayer.FAJR, nothing))
        assertEquals(BarUse.Ask, barUse(day, null, nothing))
        assertEquals(BarUse.InUse(Prayer.MAGHRIB), barUse(day, Prayer.MAGHRIB, nothing.withVoice(Prayer.MAGHRIB, "day-voice")))
    }

    @Test
    fun theSecondStepStartsWithWhatTheReaderCameFor() {
        assertEquals(setOf(Prayer.ASR), startingTicks(day, Prayer.ASR))
        assertEquals(day.fits().toSet(), startingTicks(day, null))
        assertEquals(emptySet(), startingTicks(day, Prayer.FAJR))
    }

    @Test
    fun theFootOfTheSecondStepSaysWhatIsReplacedBeforeItIsReplaced() {
        val settings = CallSettings().withVoice(Prayer.DHUHR, "day-voice").with(Prayer.ASR, CallKind.Notice)
        assertEquals("Maghrib" to "Now: Off", chosenWords(listOf(Prayer.MAGHRIB), settings, voices))
        assertEquals("Asr" to "Now: Quiet notice", chosenWords(listOf(Prayer.ASR), settings, voices))
        assertEquals("Dhuhr" to "Now: Voice day-voice", chosenWords(listOf(Prayer.DHUHR), settings, voices))
        assertEquals("2 prayers" to "Asr and Maghrib", chosenWords(listOf(Prayer.ASR, Prayer.MAGHRIB), settings, voices))
        assertFailsWith<IllegalStateException> { CallSettings().withVoice(Prayer.DHUHR, "gone-voice").nowWords(Prayer.DHUHR, voices) }
    }

    @Test
    fun theVoicesToGetAreThoseNotHereAndNotOnTheirWay() {
        val states = mapOf(fajrOnly.pack.id to PackState.NotYet, day.pack.id to PackState.Ready)
        assertEquals(listOf(fajrOnly), voicesToGet(voices, states, removing = emptySet()))
        assertEquals(voices, voicesToGet(voices, states, removing = setOf(day.pack.id)))
        assertEquals(listOf(fajrOnly), voicesToGet(voices, states + (day.pack.id to PackState.Waiting), removing = emptySet()))
        assertEquals(voices, voicesToGet(voices, mapOf(fajrOnly.pack.id to PackState.Paused(10), day.pack.id to PackState.NotYet), removing = emptySet()))
        assertFailsWith<IllegalStateException> { voicesToGet(voices, mapOf(fajrOnly.pack.id to PackState.Ready), removing = emptySet()) }
    }

    @Test
    fun aRowIsEitherForPlayingOrForGettingNeverBothAndSaysHowLongTheVoiceIs() {
        val here = voiceRowState(day, PackState.Ready, removing = false, playback = AdhanPlayback.Idle, usedFor = listOf(Prayer.ASR, Prayer.MAGHRIB))
        assertEquals("2:30 · In use for Asr and Maghrib", here.line)
        assertEquals(PlayRingState.Ready, here.ring)
        assertNull(here.word)
        val missing = voiceRowState(day, PackState.NotYet, removing = false, playback = AdhanPlayback.Idle, usedFor = emptyList())
        assertTrue(missing.line.startsWith("2:30 · "))
        assertNull(missing.ring)
        assertNotNull(missing.word)
        // A voice whose removal was asked for is offered again, as the lists of downloads do, and its ring is gone with its file.
        val leaving = voiceRowState(day, PackState.Ready, removing = true, playback = AdhanPlayback.Idle, usedFor = emptyList())
        assertNull(leaving.ring)
        assertNotNull(leaving.word)
    }

    @Test
    fun onlyTheVoiceThePlayerIsAboutMovesTheOthersWait() {
        assertEquals(PlayRingState.Playing, ringOf("day-voice", AdhanPlayback.Playing("day-voice")))
        assertEquals(PlayRingState.Paused, ringOf("day-voice", AdhanPlayback.Paused("day-voice")))
        assertEquals(PlayRingState.Ready, ringOf("fajr-voice", AdhanPlayback.Playing("day-voice")))
        assertEquals(PlayRingState.Problem, ringOf("day-voice", AdhanPlayback.Failed("day-voice", "It did not play")))
    }
}
