package com.example.quran.core.model.translation

import com.example.quran.core.model.AyahRef

/** One explanation of one translation: the ayah, the translation it belongs to, and its number in that ayah, counted from 1. */
data class ExplanationPlace(val ref: AyahRef, val translationId: String, val number: Int)

/**
 * The place of the number of an explanation inside a line: [number] stands where the line without its numbers has its letter [at]. It counts from 1 in every ayah, also where the publisher counts on
 * through the surah, so the reader always finds explanation 1 first.
 */
data class ExplanationMark(val number: Int, val at: Int)

/** A line of a translation without the numbers of its explanations ([text], every other letter as published), and where they stood. */
class ExplainedLine(val text: String, val marks: List<ExplanationMark>)

/**
 * What the translators explain about their own translation, ayah by ayah. In the line of an ayah stand numbers such as `[1]` and `[2]`, and [of] gives the explanations in that order.
 * They are the translators' words, kept exactly as published. Most ayat have none.
 */
class Explanations(private val bySurah: List<List<List<String>>>) {
    fun of(ref: AyahRef): List<String> = surah(ref.surah)[ref.ayah - 1]

    /** The explanations of every ayah of a surah (surah number 1..114). */
    fun surah(number: Int): List<List<String>> = bySurah[number - 1]

    companion object {
        private val MARK = Regex("""\[(\d+)]""")

        /** The numbers in [line], in the order they stand. */
        fun numbersIn(line: String): List<Int> = MARK.findAll(line).map { it.groupValues[1].toInt() }.toList()

        /** Takes the numbers out of [line] and says where they were. The words in brackets that the translators added are no numbers and stay. */
        fun read(line: String): ExplainedLine {
            val marks = mutableListOf<ExplanationMark>()
            val text = StringBuilder(line.length)
            var from = 0
            for (match in MARK.findAll(line)) {
                text.append(line, from, match.range.first)
                marks += ExplanationMark(marks.size + 1, text.length)
                from = match.range.last + 1
            }
            return ExplainedLine(text.append(line, from, line.length).toString(), marks)
        }
    }
}
