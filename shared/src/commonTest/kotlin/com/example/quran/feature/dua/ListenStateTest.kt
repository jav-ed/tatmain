package com.example.quran.feature.dua

import com.example.quran.feature.dua.page.ListenState
import com.example.quran.feature.dua.page.listenStateOf
import com.example.quran.feature.dua.page.listenStateOfDua
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the Listen of a passage shows for what is heard of the dua: only the passage that is heard follows the sound, the others stay ready. Numbers and made-up messages only. */
class ListenStateTest {
    private fun state(hearing: DuaHearing, passage: Int = 1, ayat: Int = 3, canStart: Boolean = true) = listenStateOf(hearing, passage, ayat, canStart)

    @Test
    fun aVoiceThatCannotStartTheSurahOffersNothingToPressWhateverIsHeard() {
        assertEquals(ListenState.Unavailable, state(DuaHearing.Silent, canStart = false))
        assertEquals(ListenState.Unavailable, state(DuaHearing.Hearing(passage = 1, ayah = 2, isPlaying = true), canStart = false))
    }

    @Test
    fun theHeardPassageFollowsTheSoundAndShowsItsAyahOnlyWhereTheyAreSeveral() {
        val playing = DuaHearing.Hearing(passage = 1, ayah = 7, isPlaying = true)

        assertEquals(ListenState.Playing(ayah = 7), state(playing, ayat = 3))
        assertEquals(ListenState.Playing(ayah = null), state(playing, ayat = 1))
        assertEquals(ListenState.Paused(ayah = 7), state(playing.copy(isPlaying = false), ayat = 3))
    }

    @Test
    fun aPassageThatIsBeingGotReadyAndOneThatFailedSayTheSame() {
        assertEquals(ListenState.Starting(), state(DuaHearing.Starting(passage = 1)))
        assertEquals(ListenState.Starting("Trying again · 2 of 3"), state(DuaHearing.Starting(passage = 1, retry = "Trying again · 2 of 3")))
        assertEquals(ListenState.Failed("made up reason"), state(DuaHearing.Problem(passage = 1, message = "made up reason")))
    }

    @Test
    fun theOtherPassagesStayReadyWhileOneSounds() {
        assertEquals(ListenState.Ready, state(DuaHearing.Silent))
        assertEquals(ListenState.Ready, state(DuaHearing.Hearing(passage = 0, ayah = 2, isPlaying = true), passage = 1))
        assertEquals(ListenState.Ready, state(DuaHearing.Starting(passage = 0), passage = 1))
        assertEquals(ListenState.Ready, state(DuaHearing.Problem(passage = 0, message = "made up reason"), passage = 1))
    }

    @Test
    fun theListenOfTheWholeDuaFollowsWhateverOfItIsHeardAndIsReadyAgainAfterAProblem() {
        assertEquals(ListenState.Ready, listenStateOfDua(DuaHearing.Silent))
        assertEquals(ListenState.Ready, listenStateOfDua(DuaHearing.Problem(passage = 2, message = "made up reason")))
        assertEquals(ListenState.Starting(), listenStateOfDua(DuaHearing.Starting(passage = 2)))
        assertEquals(ListenState.Playing(ayah = null), listenStateOfDua(DuaHearing.Hearing(passage = 2, ayah = 4, isPlaying = true)))
        assertEquals(ListenState.Paused(ayah = null), listenStateOfDua(DuaHearing.Hearing(passage = 2, ayah = 4, isPlaying = false)))
    }

    @Test
    fun onlyAPassageThatSoundsOrIsBeingGotReadyIsSounding() {
        assertEquals(null, DuaHearing.Silent.sounding)
        assertEquals(null, DuaHearing.Problem(passage = 3, message = "made up reason").sounding)
        assertEquals(3, DuaHearing.Starting(passage = 3).sounding)
        assertEquals(3, DuaHearing.Hearing(passage = 3, ayah = 1, isPlaying = false).sounding)
    }
}
