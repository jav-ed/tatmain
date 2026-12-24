package com.example.quran.core.translations.updates

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.time.CalendarDay

/** Which version of a translation a file is, and which of two is newer. Tanzil writes a date, "July 30, 2012", at the end of each file. */
internal object TranslationVersion {
    /** The version a downloaded file says it is. The file is asked and not the receipt: only the file knows. */
    fun held(store: DownloadStore, pack: DownloadPack): String {
        check(pack.provider == DataProvider.Tanzil) { "How ${pack.provider} writes the version into a downloaded translation is not known here: ${pack.id}" }
        return LAST_UPDATE.find(store.tailOf(pack.files.single(), FOOTER_BYTES))?.groupValues?.get(1)?.trim() ?: error("The downloaded translation ${pack.id} does not say when it was last updated")
    }

    /** Whether [other] was published after [held]. */
    fun isNewer(other: String, held: String): Boolean = day(other) > day(held)

    fun day(date: String): CalendarDay {
        val parts = DATE.matchEntire(date) ?: error("Not a date as Tanzil writes it: $date")
        val (month, day, year) = parts.destructured
        val number = MONTHS.indexOf(month) + 1
        check(number > 0) { "No month is called $month, in $date" }
        return CalendarDay(year.toInt(), number, day.toInt())
    }

    private const val FOOTER_BYTES = 4_096
    private val LAST_UPDATE = Regex("""#\s+Last Update:\s*(.*)""")
    private val DATE = Regex("""([A-Z][a-z]+) (\d{1,2}), (\d{4})""")
    private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
}
