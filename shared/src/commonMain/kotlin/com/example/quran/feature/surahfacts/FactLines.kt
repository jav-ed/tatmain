package com.example.quran.feature.surahfacts

import com.example.quran.core.model.SURAH_COUNT

/** One fact of the facts page: what it is about, and what is known. */
data class Fact(val label: String, val value: String)

/**
 * The facts as the page draws them: the counts of the surah as large figures, the pairs under them (where and when it was revealed, where it lies in the juz and the Mushaf) and the prostrations,
 * which are one line for each place and so can take several lines.
 */
data class FactSheet(val counts: List<Fact>, val pairs: List<List<Fact>>, val prostration: Fact)

/** The facts of one surah in the groups and the order they are shown. */
fun SurahFacts.sheet(): FactSheet = FactSheet(
    counts = listOf(
        Fact("Ayat", formatCount(surah.ayahCount)),
        Fact("Words", formatCount(wordCount)),
        Fact("Rukus", formatCount(surah.rukuCount)),
    ),
    pairs = listOf(
        listOf(Fact("Revealed in", surah.revelationPlace.placeName), Fact("Order of revelation", "${surah.revelationOrder} of $SURAH_COUNT")),
        listOf(Fact("Juz", range(firstJuz, lastJuz)), Fact("Mushaf pages", range(firstPage, lastPage))),
    ),
    prostration = Fact("Prostration", prostrationText()),
)

private fun range(first: Int, last: Int) = if (first == last) "$first" else "$first to $last"

// One place to a line, so a long list never breaks in the middle of "Ayah 77 (recommended)".
private fun SurahFacts.prostrationText(): String =
    if (prostrations.isEmpty()) "None" else prostrations.joinToString("\n") { "Ayah ${it.start.ayah} (${if (it.obligatory) "obligatory" else "recommended"})" }

/** A whole number with a comma between the thousands, for example 6,144. */
fun formatCount(number: Int): String = number.toString().reversed().chunked(3).joinToString(",").reversed()
