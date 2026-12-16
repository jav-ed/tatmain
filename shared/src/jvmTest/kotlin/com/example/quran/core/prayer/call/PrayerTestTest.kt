package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.FixedAdhanPlayer
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.adhan.AdhanVolume
import com.example.quran.core.prayer.adhan.isCall
import com.example.quran.core.prayer.adhan.isPreview
import kotlin.test.*

class PrayerTestTest {
    @Test
    fun onlyTheCurrentTicketMayFireAndNeverLate() {
        val pending = PrayerTest.Pending("second", 100_000L, null, AdhanVolume.Alarm)
        assertEquals(15, pending.secondsLeft(85_000))
        assertEquals(1, pending.secondsLeft(99_999))
        assertEquals(0, pending.secondsLeft(100_000))
        assertFalse(pending.accepts("first", 100_000))
        assertFalse(pending.accepts("second", 99_999))
        assertTrue(pending.accepts("second", 100_002))
        assertFalse(pending.accepts("second", 116_000))
        assertTrue(pending.expired(116_000))
        assertTrue(pending.expired(84_999))
    }

    @Test
    fun silentTestDoesNotRequireAudioOrChangeTheWeeklyPlan() {
        val grants = CallPermissions(true, true, adhanAllowed = false)
        val scheduler = FixedCallScheduler(grants)
        val regular = CallNotice("regular", 200_000, "Prayer", "Notice", false)
        scheduler.replace(listOf(regular))
        scheduler.test.start(null, AdhanVolume.Alarm)
        val pending = assertIs<PrayerTest.Pending>(scheduler.test.state.value)
        assertNull(pending.voiceId)
        scheduler.test.cancel("other")
        assertEquals(pending, scheduler.test.state.value)
        scheduler.test.cancel(pending.id)
        assertEquals(PrayerTest.Idle, scheduler.test.state.value)
        assertEquals(listOf(regular), scheduler.set)
        assertFalse(grants.permitsTest("voice"))
        assertFalse(grants.copy(exactAlarmsAllowed = false).permitsTest(null))
    }

    @Test
    fun immediateSoundChecksThePlaybackChannelWithoutSchedulingAnything() {
        val permissions = CallPermissions(true, false, true)
        val scheduler = FixedCallScheduler(permissions)
        scheduler.test.start("voice", AdhanVolume.Media, scheduled = false)
        assertTrue(scheduler.set.isEmpty())
        assertEquals("voice", scheduler.shown.single().voiceId)
        assertEquals(AdhanVolume.Media, scheduler.shown.single().volume)
        assertFalse(permissions.permitsTest("voice"))
        assertFalse(permissions.copy(adhanAllowed = false).permitsTest("voice", scheduled = false))
    }

    @Test
    fun skipCountdownKeepsSoundAndConsumesOnlyTheMatchingTestOnce() {
        val scheduler = FixedCallScheduler(CallPermissions(true, true))
        val test = scheduler.test
        test.start(null, AdhanVolume.Alarm)
        val old = assertIs<PrayerTest.Pending>(test.state.value)
        test.cancel(old.id)
        test.start("voice", AdhanVolume.Media)
        val pending = assertIs<PrayerTest.Pending>(test.state.value)
        test.runNow(old.id)
        assertEquals(pending, test.state.value)
        test.runNow(pending.id)
        test.runNow(pending.id)
        assertEquals(PrayerTest.Sent(sound = true, scheduled = false), test.state.value)
        assertEquals("voice", scheduler.shown.single().voiceId)
        assertEquals(AdhanVolume.Media, scheduler.shown.single().volume)
        assertTrue(scheduler.set.isEmpty())
    }

    @Test
    fun onlyACompletedSessionCanReplayAndAnOldTapCannotReplaceACall() {
        val audio = FixedAdhanPlayer { 180_000 }
        val test = PrayerTest.notification(PrayerTest.PREFIX + "sample", 0, "sample", AdhanVolume.Media, false)
        val done = AdhanPlayback.Finished(test, 7990)
        audio.state.value = done
        assertFalse(done.isCall)
        audio.replay(done)
        assertEquals(AdhanPlayback.Playing("sample", testing = true), audio.state.value)
        audio.stop()
        audio.replay(done)
        assertEquals(AdhanPlayback.Idle, audio.state.value)
        val regular = CallNotice("regular", 0, "Prayer", "Call", false, "night", prayer = Prayer.ISHA)
        val ended = AdhanPlayback.Finished(regular, 180_000)
        audio.state.value = ended
        audio.replay(ended)
        audio.replay(done)
        assertEquals(AdhanPlayback.Playing("night", Prayer.ISHA), audio.state.value)
        assertEquals(0, audio.progress.value?.positionMs)
    }

    @Test
    fun aSoundTestHasStopWithoutPreviewControlsOrAFakePrayer() {
        val sample = AdhanPlayback.Playing("voice", testing = true)
        assertTrue(sample.isCall)
        assertFalse(sample.isPreview)
        assertNull(sample.activePrayer)
        assertFailsWith<IllegalArgumentException> { CallNotice("regular", 0, "Test", "", false, "voice") }
    }
}
