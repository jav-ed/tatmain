package com.example.quran.feature.personal.goals

import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.ReadingGoal

/** The ayat of one day's portion of a plan, from [first] to [last] in reading order (a portion at the end of the Quran carries on from the start of it), [count] ayat. */
data class Portion(val first: AyahRef, val last: AyahRef, val count: Int)

/**
 * Where the reader is on a reading goal (feature P6), worked out from the goal and the days the reader marked. The plan walks through all the ayat of
 * the Quran in order, [ReadingGoal.ayahsPerDay] a day, from the ayah where the goal began, and the ayat marked so far are how far it has got. Nothing here
 * is a deadline: a day not marked changes nothing but the day the plan inshallah ends, and a reader who marks more than a portion moves ahead.
 * [today] is the day now, as days since 1970 in the reader's time zone.
 */
class ReadingPlan(val goal: ReadingGoal, days: Map<Long, Int>, private val numbering: AyahNumbering, val today: Long) {
    init {
        require(goal.startIndex < numbering.total) { "The goal starts at ayah number ${goal.startIndex}, the Quran has ${numbering.total} ayat" }
    }

    val total: Int = numbering.total

    /** How many ayat of the plan the reader marked as read, over all the days. */
    val doneAyahs: Int = days.values.sum().coerceAtMost(total)

    val remaining: Int = total - doneAyahs

    /** The reader has read the whole Quran through this goal. */
    val finished: Boolean get() = remaining == 0

    /** How many ayat were marked today. */
    val doneToday: Int = days[today] ?: 0

    /** Today's portion has been marked. */
    val todayDone: Boolean get() = doneToday >= goal.ayahsPerDay

    /** How much of the Quran is done, in whole percent (rounded down, so 100 means all of it). */
    val percent: Int get() = (doneAyahs.toLong() * 100 / total).toInt()

    /** The portion to read next, or null when the plan is finished. It is the one to read today (the rest of it when a part is marked), or, once today's is marked, another full one. */
    val next: Portion?
        get() {
            if (finished) return null
            val start = (goal.startIndex + doneAyahs) % total
            // With a part of today's portion marked, what is offered is the rest of it, so marking it completes the day.
            val count = minOf(if (doneToday in 1 until goal.ayahsPerDay) goal.ayahsPerDay - doneToday else goal.ayahsPerDay, remaining)
            return Portion(numbering.refAt(start), numbering.refAt((start + count - 1) % total), count)
        }

    /** The day the plan ends if the reader goes on at the pace of the goal (the day of the last portion), or null when it is finished. */
    val finishDay: Long?
        get() {
            if (finished) return null
            val leftToday = if (todayDone) 0 else minOf(goal.ayahsPerDay - doneToday, remaining)
            val after = remaining - leftToday
            return today + (after + goal.ayahsPerDay - 1) / goal.ayahsPerDay
        }
}

/** The ayat a day that finish the Quran in [days] days (rounded up, so the last day is never longer than the others). */
fun ayahsPerDayToFinishIn(days: Int, total: Int): Int {
    require(days >= 1) { "A goal needs at least one day" }
    return (total + days - 1) / days
}

/** The numbers the reader can step through for a goal of their own: small steps where a few ayat matter, larger ones where they do not. */
val AYAHS_PER_DAY_STEPS: List<Int> = listOf(1, 2, 3, 5, 7, 10, 15, 20, 25, 30, 40, 50, 75, 100, 150, 200, 300, 500)

/** A number with the sign the language puts between thousands: 6236 becomes "6,236", in German "6.236". */
fun withThousands(number: Int): String {
    val digits = number.toString()
    return digits.reversed().chunked(3).joinToString(SharedStatesText.thousands).reversed()
}
