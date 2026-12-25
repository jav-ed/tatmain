package com.example.quran.feature.personal.goals

import com.example.quran.core.model.words.Glance
import com.example.quran.core.personal.ReadingGoal

/**
 * What the reading goal says on its line of the main menu: how many ayat of today's portion are marked, in words and as the share the ring shows. Without a goal the line
 * says what a goal is, so a reader who has none learns that there is one to set. [days] are the ayat marked on each day, [today] the day now as days since 1970.
 */
fun goalGlance(goal: ReadingGoal?, days: Map<Long, Int>, today: Long): Glance {
    if (goal == null) return Glance(caption = "A gentle daily portion")
    val doneToday = days[today] ?: 0
    return Glance(
        caption = "$doneToday of ${goal.ayahsPerDay} ${if (goal.ayahsPerDay == 1) "ayah" else "ayat"} today",
        // A reader who marks more than the portion has still filled the day, not more than the day.
        progress = (doneToday.toFloat() / goal.ayahsPerDay).coerceIn(0f, 1f),
    )
}
