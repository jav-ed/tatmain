package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.feature.prayer.call.CallWords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The plan of the calls without a phone: it must give the same moments the page of the day shows (both ask the same function), leave out what has passed, name the days that have
 * no times, and ask for a place before planning a call.
 */
class CallPlanTest {
    private val makkah = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val tromso = PrayerPlace("Tromso", "Norway", Coordinates(69.6492, 18.9553), "Arctic/Longyearbyen")
    private val settings = PrayerSettings(place = makkah, method = CalculationMethod.MuslimWorldLeague)
    private val clock = FakeZonedClock(0)
    private val monday = CalendarDay(2026, 10, 12)

    private fun utc(day: CalendarDay, hour: Int, minute: Int = 0): Long = day.startUtcSeconds + hour * 3600L + minute * 60L

    private fun planned(prayer: PrayerSettings, calls: CallSettings, now: Long, days: Int = CALL_DAYS) =
        assertIs<CallOutlook.Planned>(callPlan(prayer, calls, clock, now, days))

    // Nine o'clock UTC is noon in Makkah: the wall date there is the date of the day, as the page of that day reads it.
    private fun pageTime(day: CalendarDay, prayer: Prayer): Long =
        assertIs<PrayerOutlook.Ready>(prayerOutlook(settings, clock, utc(day, 9))).timeOf(prayer).utcSeconds

    private val fajrAndIsha = CallSettings().with(Prayer.FAJR, CallKind.Notice).with(Prayer.ISHA, CallKind.Notice)

    @Test
    fun nothingTurnedOnIsNothingToSetWhateverIsMissing() {
        assertEquals(CallOutlook.NothingOn, callPlan(PrayerSettings(), CallSettings(), clock, 0))
    }

    @Test
    fun callsNeedAPlaceAndUseTheSameDefaultAsPrayerTimes() {
        assertEquals(CallOutlook.NotSet, callPlan(PrayerSettings(), fajrAndIsha, clock, 0))
        val placeOnly = PrayerSettings(place = makkah)
        val actual = callPlan(placeOnly, fajrAndIsha, clock, 0)
        assertTrue(actual is CallOutlook.Planned)
        assertEquals(callPlan(placeOnly.copy(method = CalculationMethod.Karachi), fajrAndIsha, clock, 0), actual)
    }

    @Test
    fun aCallIsMadeForEachPrayerThatIsOnForEachOfTheSevenDays() {
        val plan = planned(settings, fajrAndIsha, utc(monday, 0))
        assertEquals(CALL_DAYS * 2, plan.calls.size)
        assertEquals(emptyList(), plan.daysWithoutTimes)
        assertEquals(setOf(Prayer.FAJR, Prayer.ISHA), plan.calls.map { it.prayer }.toSet())
        assertEquals(plan.calls.sortedBy { it.utcSeconds }, plan.calls, "the first call is first")
    }

    @Test
    fun theMomentOfACallIsTheTimeThePageOfThatDayShows() {
        val plan = planned(settings, fajrAndIsha, utc(monday, 0))
        for (offset in 0 until CALL_DAYS) {
            val day = monday.plusDays(offset)
            for (prayer in listOf(Prayer.FAJR, Prayer.ISHA)) {
                assertTrue(plan.calls.any { it.prayer == prayer && it.utcSeconds == pageTime(day, prayer) }, "$prayer of $day is not in the plan")
            }
        }
    }

    @Test
    fun aReminderComesTheChosenMinutesBeforeEveryPrayerThatIsOn() {
        val plan = planned(settings, fajrAndIsha.copy(reminderMinutes = 15), utc(monday, 0))
        assertEquals(CALL_DAYS * 4, plan.calls.size)
        val reminders = plan.calls.filter { it.moment == CallMoment.Reminder }
        assertEquals(CALL_DAYS * 2, reminders.size)
        reminders.forEach { assertEquals(it.prayerUtcSeconds - 15 * 60, it.utcSeconds) }
        assertTrue(plan.calls.filter { it.moment == CallMoment.AtPrayer }.all { it.utcSeconds == it.prayerUtcSeconds && it.minutesBefore == 0 })
    }

    @Test
    fun aMomentThatHasPassedIsNeverInThePlan() {
        val fajr = pageTime(monday, Prayer.FAJR)
        val afterFajr = planned(settings, fajrAndIsha, fajr + 60)
        assertTrue(afterFajr.calls.none { it.utcSeconds <= fajr + 60 }, "the Fajr that has begun is not called late")
        // The prayer is ahead but its reminder has passed: only the call at the time is made.
        val inTheReminder = planned(settings, fajrAndIsha.copy(reminderMinutes = 15), fajr - 5 * 60)
        val first = inTheReminder.calls.first()
        assertEquals(CallMoment.AtPrayer, first.moment)
        assertEquals(fajr, first.utcSeconds)
    }

    @Test
    fun theDayIsTheDayAtThePlaceAndNotAtTheUtcClock() {
        // 22:00 UTC on Monday is already Tuesday 01:00 in Makkah: today's calls are Tuesday's, and Monday's Isha is not planned.
        val plan = planned(settings, fajrAndIsha, utc(monday, 22))
        assertEquals(pageTime(monday.plusDays(1), Prayer.FAJR), plan.calls.first().utcSeconds)
        assertTrue(plan.calls.none { it.utcSeconds == pageTime(monday, Prayer.ISHA) })
    }

    @Test
    fun dhuhrOnAFridayIsTheJumuahCall() {
        val friday = CalendarDay(2026, 10, 16)
        val plan = planned(settings, CallSettings().with(Prayer.DHUHR, CallKind.Notice), utc(monday, 0))
        val calls = plan.calls.associateBy { CalendarDay.fromUtcSeconds(it.utcSeconds, 3 * 3600) }
        assertEquals(true, calls.getValue(friday).friday)
        assertEquals("Jumu'ah", CallWords.title(calls.getValue(friday)))
        assertEquals("Dhuhr", CallWords.title(calls.getValue(monday)))
    }

    @Test
    fun daysWithoutTimesAreNamedAndSkippedInsteadOfFilledWithMadeUpTimes() {
        val sunDoesNotSet = PrayerSettings(place = tromso, method = CalculationMethod.MuslimWorldLeague)
        val june = CalendarDay(2026, 6, 20)
        val plan = planned(sunDoesNotSet, fajrAndIsha, utc(june, 0))
        assertEquals(CALL_DAYS, plan.daysWithoutTimes.size, "every day of the window has no Isha or no Fajr at 69 degrees north in June")
        assertEquals(emptyList(), plan.calls)
    }

    @Test
    fun theWordsAreThePrayerTheTimeOnTheWallAndThePlace() {
        val plan = planned(settings, CallSettings().with(Prayer.ASR, CallKind.Notice).copy(reminderMinutes = 10), utc(monday, 0))
        val reminder = plan.calls.first()
        assertEquals(CallMoment.Reminder, reminder.moment)
        assertEquals("Asr in 10 minutes", CallWords.title(reminder))
        val onTheWall = CallWords.text(reminder, ClockStyle.Hours24)
        assertTrue(onTheWall.endsWith(" · Makkah"), onTheWall)
        assertTrue(Regex("""\d\d:\d\d · Makkah""").matches(onTheWall), onTheWall)
        assertTrue(Regex("""\d{1,2}:\d\d (AM|PM) · Makkah""").matches(CallWords.text(reminder, ClockStyle.Hours12)))
    }

    @Test
    fun everyCallHasItsOwnIdAndTheSameCallKeepsItsIdWhenThePlanIsMadeAgain() {
        val first = planned(settings, fajrAndIsha.copy(reminderMinutes = 10), utc(monday, 0)).calls
        val ids = first.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(ids, planned(settings, fajrAndIsha.copy(reminderMinutes = 10), utc(monday, 0)).calls.map { it.id })
    }

    @Test
    fun theChoicesAreFivePrayersAndKnownMinutesAndNothingElse() {
        assertFailsWith<IllegalArgumentException> { CallSettings().with(Prayer.SUNRISE, CallKind.Notice) }
        assertFailsWith<IllegalArgumentException> { CallSettings(reminderMinutes = 7) }
        // Under 10 minutes the nine minutes that Android allows between two exact alarms of an app could make the call at the prayer late.
        assertFailsWith<IllegalArgumentException> { CallSettings(reminderMinutes = 5) }
        assertTrue(CallSettings.REMINDER_CHOICES.filter { it > 0 }.all { it >= 10 })
        assertFailsWith<IllegalArgumentException> { CallSettings(kinds = mapOf(Prayer.FAJR to CallKind.Notice)) }
        assertEquals(false, CallSettings().anyOn)
        assertEquals(true, CallSettings().with(Prayer.ISHA, CallKind.Notice).anyOn)
    }
}
