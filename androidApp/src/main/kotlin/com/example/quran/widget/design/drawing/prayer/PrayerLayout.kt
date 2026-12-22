package com.example.quran.widget.design.drawing.prayer

import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.appearance.PaperStyle
import com.example.quran.widget.appearance.TimetableLayout
import com.example.quran.widget.appearance.Treatment

/** The ways a prayer widget can stand on the home screen. Every design draws the same ones, so [prayerLayout] is the only place that decides. */
internal enum class PrayerLayout {
    /** The next prayer alone, in one line. */
    Line,
    /** The next prayer alone, large. */
    Focus,
    /** The six times in one row, nothing else: the lowest strips. */
    Row,
    /** The six times along a line that shows how far the day has come. */
    Thread,
    /** The six times as a list that fills the card: a narrow one, or any when the text is very large. */
    Table,
    /** The next prayer with the list beside it. */
    Beside,
    /** The next prayer with the list under it. */
    Below,
    /** The next prayer with one or two rows of times under it. */
    Grid;

    /** The six times fill the card without a large heading, so ornament that belongs behind a heading would run through them. */
    val onlyTimes get() = this == Row || this == Thread || this == Table
}

/** [alone] is the Next prayer widget. Prayer times always shows the times of the day, unless the reader chose Next only (owner, 2026-12-22). */
internal fun prayerLayout(width: Float, height: Float, scale: Float, look: Appearance, clock: String, alone: Boolean): PrayerLayout {
    if (alone || look.layout == TimetableLayout.Focus) return if (height < LINE) PrayerLayout.Line else PrayerLayout.Focus
    if (width < WIDE) return if (height < TABLE) PrayerLayout.Line else PrayerLayout.Table
    if (height < THREAD) return PrayerLayout.Row
    if (height < CARD) return PrayerLayout.Thread
    // Very large text leaves no room for a heading and six times on a card this low: the times get all of it.
    if (scale > 1.65f && height < TALL) return PrayerLayout.Table
    val roomForRows = height < 357f && width >= 310f && scale <= 1.18f && clock.length <= 5
    val list = when (look.layout) {
        TimetableLayout.List -> true
        TimetableLayout.Grid -> false
        else -> !roomForRows || look.prefersList
    }
    if (!list) return PrayerLayout.Grid
    if (height >= TALL) return PrayerLayout.Below
    // The narrowing arch holds two columns only when the reader asks for the list.
    return if (look.treatment == Treatment.Arch && look.layout != TimetableLayout.List) PrayerLayout.Grid else PrayerLayout.Beside
}

// Plain has no picture to show, and the dial of Meridian needs the height of the card for itself.
private val Appearance.prefersList get() = treatment == Treatment.Paper && (paper == PaperStyle.Plain || paper == PaperStyle.Meridian)

/** From this width six columns, or a heading with a list beside it, can be read. */
internal const val WIDE = 248f
private const val LINE = 96f
private const val THREAD = 80f
private const val TABLE = 128f
private const val CARD = 154f
private const val TALL = 320f
