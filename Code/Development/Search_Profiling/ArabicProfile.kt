package quran.profiling

import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.model.text.ArabicFold
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.surahlist.search.arabicHighlight
import com.example.quran.feature.surahlist.search.searchArabic

private data class HighlightCase(val ref: AyahRef, val shown: String, val form: String, val word: String, val aligned: Boolean, val cells: Long)

/** Samples imported data by reference. Keys and query words are derived through the existing app code and never logged. */
suspend fun arabicProfile(sources: Map<String, Source>) {
    val shown = TanzilTextParser.parse(sources.getValue("arabic-shown").read()).passages
    val forms = TanzilTextParser.parse(sources.getValue("arabic-search").read()).passages.map(ArabicFold::fold)
    val cases = (1..114).flatMap { surah ->
        forms.surah(surah).mapIndexedNotNull { at, form ->
            val word = form.split(' ').firstOrNull { it.length >= 2 } ?: return@mapIndexedNotNull null
            val ref = AyahRef(surah, at + 1)
            val text = shown.ayah(ref)
            val shownWords = text.split(' ').count { token -> token.any { ArabicFold.foldLetter(it) != null } }
            val aligned = shownWords != form.count { it == ' ' } + 1
            val cells = (form.count { it != ' ' } + 1L) * (text.count { ArabicFold.foldLetter(it) != null } + 1L)
            HighlightCase(ref, text, form, word, aligned, cells)
        }
    }
    val ordinary = cases.filter { !it.aligned }
    val aligned = cases.filter { it.aligned }
    report("arabic_corpus", mapOf("cases" to cases.size, "ordinary" to ordinary.size, "alignment" to aligned.size, "max_matrix_cells" to aligned.maxOf { it.cells }))
    // Exercise both paths before the full-corpus pass; individual rows still include timing overhead.
    repeat(3) { (ordinary.take(100) + aligned.take(100)).forEach { blackhole += arabicHighlight(it.shown, it.form, listOf(it.word)).size } }
    val samples = cases.map { case ->
        val started = System.nanoTime()
        blackhole += arabicHighlight(case.shown, case.form, listOf(case.word)).size
        case to (System.nanoTime() - started) / 1e6
    }
    for ((name, subset) in listOf("ordinary" to samples.filter { !it.first.aligned }, "alignment" to samples.filter { it.first.aligned })) {
        report("arabic_rows", mapOf("path" to name) + summaries(subset.map { it.second }))
    }
    aligned.sortedByDescending { it.cells }.take(5).forEach { case ->
        report("arabic_matrix", mapOf("ref" to case.ref, "cells" to case.cells))
        measure("arabic.highlight.worst.${case.ref}", 20, 5) { blackhole += arabicHighlight(case.shown, case.form, listOf(case.word)).size }
    }
    // Count frequent terms from imported keys; no authored or stored Quran snippets are introduced.
    val frequent = cases.flatMap { it.form.split(' ') }.filter { it.length >= 2 }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3)
    frequent.forEachIndexed { index, entry ->
        val found = searchArabic(forms, entry.key, 50)
        report("arabic_query", mapOf("case" to index, "total" to found.total, "retained" to found.hits.size))
        measure("arabic.scan.case$index", 20, 5) { blackhole += searchArabic(forms, entry.key, 50).total }
        measure("arabic.highlight.first50.case$index", 20, 5) {
            found.hits.forEach { hit -> blackhole += arabicHighlight(shown.ayah(hit.ref), hit.form, listOf(entry.key)).size }
        }
    }
}
