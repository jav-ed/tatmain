package com.example.quran.core.calendar.count

import com.example.quran.core.time.CalendarDay

/** One line of [HijriWitnessFixture]: a Gregorian day and the Hijri date a witness (Aladhan or ICU) gives it. */
internal data class HijriWitnessLine(val gregorian: CalendarDay, val hijri: HijriDate) {
    companion object {
        fun parse(text: String): List<HijriWitnessLine> = text.lines().filter { it.isNotBlank() }.map { line ->
            val parts = line.trim().split(' ')
            require(parts.size == 4) { "A fixture line is `yyyy-mm-dd year month day`, this one is `$line`" }
            val (year, month, day) = parts[0].split('-').map { it.toInt() }
            HijriWitnessLine(CalendarDay(year, month, day), HijriDate(parts[1].toInt(), parts[2].toInt(), parts[3].toInt()))
        }
    }
}
