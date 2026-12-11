package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.model.Prayer
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the door under the next prayer says. The order of its states is the point: what the reader chose comes first, then what the phone still holds back, then the voice, so a
 * call that cannot sound is never shown as if it could. The door itself is walked in the offscreen flows `Prayer_Page/door_*.txt`.
 */
class SoundDoorWordsTest {
    private val allowed = CallPermissions(noticesAllowed = true, exactAlarmsAllowed = true)

    private fun door(kind: CallKind, permissions: CallPermissions = allowed, voice: String? = null, ready: Boolean = true) =
        CallPageWords.soundDoor(Prayer.MAGHRIB, kind, voice, ready, permissions)

    @Test
    fun aPrayerThatIsOffSaysOffAndInvitesAChoiceWhateverThePhoneAllows() {
        val nothing = CallPermissions(noticesAllowed = false, exactAlarmsAllowed = false, adhanAllowed = false)
        assertEquals(CallPageWords.SoundDoorWords("Sound for Maghrib", "Off", "Hear and choose"), door(CallKind.Off, nothing))
    }

    @Test
    fun aCallThatIsOnButHeldBackByThePhoneSaysSoAndStillOffersAChange() {
        val noNotices = CallPermissions(noticesAllowed = false, exactAlarmsAllowed = true)
        assertEquals(CallPageWords.SoundDoorWords("Sound for Maghrib", "Needs your phone's permission", "Change"), door(CallKind.Notice, noNotices))
        assertEquals("Needs your phone's permission", door(CallKind.Adhan, noNotices, voice = "Adam-synagda").state)
    }

    @Test
    fun theAdhanChannelHoldsBackTheAdhanAndNotTheQuietNotice() {
        val noChannel = CallPermissions(noticesAllowed = true, exactAlarmsAllowed = true, adhanAllowed = false)
        assertEquals("Quiet notice", door(CallKind.Notice, noChannel).state)
        assertEquals("Needs your phone's permission", door(CallKind.Adhan, noChannel, voice = "Adam-synagda").state)
    }

    @Test
    fun aVoiceIsNamedOnceTheCatalogueHasSaidItAndReportedMissingWhereItsRecordingIsGone() {
        assertEquals(CallPageWords.LOADING_VOICE, door(CallKind.Adhan, voice = null).state)
        assertEquals("Adam-synagda", door(CallKind.Adhan, voice = "Adam-synagda").state)
        assertEquals("Adam-synagda is not on this phone", door(CallKind.Adhan, voice = "Adam-synagda", ready = false).state)
    }
}
