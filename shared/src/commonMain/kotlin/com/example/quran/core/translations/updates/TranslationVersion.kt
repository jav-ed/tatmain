package com.example.quran.core.translations.updates

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.data.QuranEncParser
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.time.CalendarDay

/** Which version of a translation a file is, and which of two is newer. Tanzil writes a date, "July 30, 2012", at the end of each file, QuranEnc a number, 1.0.22, at the beginning. */
internal object TranslationVersion {
    /** The version a downloaded file says it is. The file is asked and not the receipt: only the file knows. */
    fun held(store: DownloadStore, pack: DownloadPack): String = when (pack.provider) {
        DataProvider.Tanzil -> LAST_UPDATE.find(store.tailOf(pack.files.single(), EDGE_BYTES))?.groupValues?.get(1)?.trim() ?: error("The downloaded translation ${pack.id} does not say when it was last updated")
        DataProvider.QuranEnc -> QuranEncParser.versionIn(store.headOf(pack.files.single(), EDGE_BYTES)) ?: error("The downloaded translation ${pack.id} does not name its version")
        else -> error("How ${pack.provider} writes the version into a downloaded translation is not known here: ${pack.id}")
    }

    /** Whether [other] was published after [held]. */
    fun isNewer(other: String, held: String): Boolean =
        if (NUMBER.matches(other) && NUMBER.matches(held)) isHigher(parts(other), parts(held)) else day(other) > day(held)

    private fun parts(number: String) = number.split('.').map { it.toInt() }

    // 1.0.10 is newer than 1.0.9, and 1.1 is newer than 1.0.9.
    private fun isHigher(one: List<Int>, two: List<Int>): Boolean {
        val at = (0 until maxOf(one.size, two.size)).firstOrNull { one.getOrElse(it) { 0 } != two.getOrElse(it) { 0 } } ?: return false
        return one.getOrElse(at) { 0 } > two.getOrElse(at) { 0 }
    }

    fun day(date: String): CalendarDay {
        val parts = DATE.matchEntire(date) ?: error("Not a date as Tanzil writes it: $date")
        val (month, day, year) = parts.destructured
        val number = MONTHS.indexOf(month) + 1
        check(number > 0) { "No month is called $month, in $date" }
        return CalendarDay(year.toInt(), number, day.toInt())
    }

    private const val EDGE_BYTES = 4_096
    private val LAST_UPDATE = Regex("""#\s+Last Update:\s*(.*)""")
    private val NUMBER = Regex("""\d+(\.\d+)*""")
    private val DATE = Regex("""([A-Z][a-z]+) (\d{1,2}), (\d{4})""")
    private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
}
