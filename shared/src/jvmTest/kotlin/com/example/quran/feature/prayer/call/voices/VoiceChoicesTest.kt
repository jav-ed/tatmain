package com.example.quran.feature.prayer.call.voices

import kotlinx.coroutines.runBlocking
import kotlin.test.assertFalse
import com.example.quran.feature.prayer.call.CallPageWords
import com.example.quran.core.design.components.controls.buttons.PlayRingState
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

    @Test
    fun ahmadIsAnExplicitFajrOptionEvenAfterChangingTheRegularDefault() = runBlocking<Unit> {
        val catalogue = AdhanVoices.load()
        val ahmad = AdhanVoices.defaultVoice(CallSettings().defaultVoiceId, catalogue)
        val settings = CallSettings(defaultVoiceId = "aladhan-a2")
        assertEquals("Ahmad Al Nufais", ahmad.name)
        assertFalse(ahmad.supports(Prayer.FAJR))
        assertEquals(emptySet(), startingTicks(ahmad, null))
        assertTrue(fitWords(ahmad, Prayer.FAJR).contains(CallPageWords.FAJR_NOTE))
        assertEquals(setOf(Prayer.FAJR), startingTicks(ahmad, Prayer.FAJR))
        for (sheet in listOf(SheetState(prayer = Prayer.FAJR), SheetState(filter = VoiceFilter.Fajr))) {
            assertEquals(listOf("malmo-2012", ahmad.id), sheet.visibleVoices(catalogue, settings, emptyMap(), emptySet()).map { it.id })
        }
        val chosen = settings.useVoice(ahmad, listOf(Prayer.FAJR))
        AdhanVoices.requireChoices(chosen, catalogue)
        assertFalse(Prayer.FAJR in chosen.availablePrayers(ahmad))
        assertFailsWith<IllegalStateException> { AdhanVoices.requireChoices(settings.withVoice(Prayer.FAJR, "aladhan-a2"), catalogue) }
        assertFailsWith<IllegalStateException> { AdhanVoices.defaultVoice("malmo-2012", catalogue) }
    }

    @Test
    fun searchingForFajrMatchesTheFilterWithoutChoosingAPrayer() = runBlocking {
        val catalogue = AdhanVoices.load()
        val settings = CallSettings()
        val ahmad = AdhanVoices.defaultVoice(settings.defaultVoiceId, catalogue)
        for (term in listOf("Fajr", " fajR ", "Fajar", "faj")) {
            val sheet = SheetState(searching = true, query = term)
            val shown = sheet.visibleVoices(catalogue, settings, emptyMap(), emptySet())
            assertEquals(listOf("malmo-2012", ahmad.id), shown.map { it.id })
            assertEquals(CallPageWords.FAJR_NOTE, sheet.voiceHint(ahmad, settings))
            assertEquals(emptySet(), startingTicks(ahmad, sheet.prayer))
        }
        assertEquals("Default", SheetState(query = "Ahmad").voiceHint(ahmad, settings))
    }

    private val fajrOnly = voice("fajr-voice", "FAJR")
    private val day = voice("day-voice", "DHUHR,ASR,MAGHRIB,ISHA")
    private val voices = listOf(fajrOnly, day)

    @Test
    fun browsingAndGettingUseTheSamePrayerAndSearchScope() {
        val settings = CallSettings().toggleFavourite(day.id)
        val states = mapOf(day.pack.id to PackState.NotYet, fajrOnly.pack.id to PackState.Ready)
        fun shown(sheet: SheetState) = sheet.visibleVoices(voices, settings, states, emptySet())
        assertEquals(listOf(fajrOnly), shown(SheetState(prayer = Prayer.FAJR)))
        assertEquals(emptyList(), voicesToGet(shown(SheetState(prayer = Prayer.FAJR)), states, emptySet()))
        assertEquals(listOf(day), shown(SheetState(prayer = Prayer.ASR)))
        assertEquals(listOf(day), shown(SheetState(filter = VoiceFilter.Saved)))
        assertEquals(listOf(fajrOnly), shown(SheetState(filter = VoiceFilter.Offline)))
        assertEquals(listOf(day), shown(SheetState(query = "  DAY-Voice ")))
        assertEquals(emptyList(), shown(SheetState(query = "fajr", prayer = Prayer.ASR)))
    }

    @Test
    fun onlyAScheduledCallOpensThePrayerPlayer() {
        assertNull(AdhanPlayback.Playing(day.id).activePrayer)
        assertNull(AdhanPlayback.Paused(day.id).activePrayer)
        assertNull(AdhanPlayback.Failed(day.id, "Unavailable").activePrayer)
        assertEquals(Prayer.FAJR, AdhanPlayback.Loading(fajrOnly.id, Prayer.FAJR).activePrayer)
        assertEquals(Prayer.FAJR, AdhanPlayback.Playing(fajrOnly.id, Prayer.FAJR).activePrayer)
    }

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
    fun savingAVoiceKeepsEveryPrayerAvailableUntilConfirmed() {
        val saved = CallSettings().toggleFavourite(day.id)
        assertEquals(day.fits(), saved.availablePrayers(day))
        val chosen = saved.useVoice(day, listOf(Prayer.ASR))
        assertEquals(day.fits() - Prayer.ASR, chosen.availablePrayers(day))
        assertEquals(listOf(Prayer.ASR), chosen.toggleFavourite(day.id).usingVoice(day))
        assertTrue(chosen.useVoice(day, day.fits()).availablePrayers(day).isEmpty())
    }

    @Test
    fun theSecondStepStartsWithWhatTheReaderCameFor() {
        assertEquals(setOf(Prayer.ASR), startingTicks(day, Prayer.ASR))
        assertEquals(emptySet(), startingTicks(day, null))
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
