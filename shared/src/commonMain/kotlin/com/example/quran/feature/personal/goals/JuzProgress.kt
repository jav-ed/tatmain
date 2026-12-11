package com.example.quran.feature.personal.goals

import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.QuranMetadata

/**
 * How far a reading plan has got in each of the thirty juz (feature P6), in the order the plan walks them: it starts in the juz of the ayah where the goal began (the first one for most
 * goals) and goes round, so a goal that began in the middle of the Quran wraps. [order] are the juz numbers, [fills] how much of each is read (0 to 1), [current] the juz being read now,
 * or null when the whole Quran is read. Only places and numbers; the juz come from the tables of the app.
 */
class JuzProgress(val order: List<Int>, val fills: List<Float>, val current: Current?) {
    /** The juz being read: its place in [order], its number, how many of its ayat are read and how many it has. */
    class Current(val index: Int, val juz: Int, val read: Int, val size: Int)
}

fun juzProgressOf(plan: ReadingPlan, numbering: AyahNumbering, metadata: QuranMetadata): JuzProgress {
    val total = numbering.total
    val firsts = metadata.juzStarts.map(numbering::indexOf)
    val ends = firsts.drop(1) + total
    val start = plan.goal.startIndex
    // The ayat read are a run of numbers from the start, going round the end of the Quran, so on a line of two laps they are [start, start + done) and a juz is met in both laps.
    val done = plan.doneAyahs
    fun readIn(juz: Int): Int = overlap(start, start + done, firsts[juz], ends[juz]) + overlap(start, start + done, firsts[juz] + total, ends[juz] + total)

    val first = firsts.indexOfLast { it <= start }
    val order = List(firsts.size) { (first + it) % firsts.size }
    val fills = order.map { readIn(it).toFloat() / (ends[it] - firsts[it]) }
    if (plan.finished) return JuzProgress(order.map { it + 1 }, fills, current = null)

    val at = (start + done) % total
    val juz = firsts.indexOfLast { it <= at }
    return JuzProgress(order.map { it + 1 }, fills, JuzProgress.Current(order.indexOf(juz), juz + 1, readIn(juz), ends[juz] - firsts[juz]))
}

private fun overlap(aFrom: Int, aTo: Int, bFrom: Int, bTo: Int): Int = maxOf(0, minOf(aTo, bTo) - maxOf(aFrom, bFrom))
