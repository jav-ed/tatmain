package com.example.quran.feature.settings.about.mistakes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.components.rows.ExpandableRow
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.mistakes.KNOWN_MISTAKES_TITLE
import com.example.quran.core.translations.mistakes.MistakeKind
import com.example.quran.core.translations.mistakes.TranslationMistakes
import com.example.quran.core.translations.mistakes.heading

/**
 * The mistakes we know of in the translations of the app that are not mended yet, and why such a text is still offered (owner, 2026-12-24). The translations on this phone ([onThisPhone]) come first,
 * because they are what the reader reads, with their places in sight; the others open in place. The words of the explanation are the owner's and keep their order: they are changed only by them.
 */
@Composable
fun KnownMistakesScreen(onThisPhone: List<TranslationChoice>, surahName: (Int) -> String, load: suspend () -> TranslationList, loadTranslation: suspend (id: String) -> Translation, onContact: () -> Unit, onBack: () -> Unit) {
    val rows by produceState<List<MistakeRow>?>(null, onThisPhone) { value = mistakeRows(load(), onThisPhone.mapTo(mutableSetOf()) { it.id }) { id -> loadTranslation(id).mistakes } }
    LazyPageScaffold(KNOWN_MISTAKES_TITLE, onBack) {
        item(key = "why") { WhyStillHere() }
        rows?.let { all ->
            val (here, elsewhere) = all.partition { it.onThisPhone }
            section("In your translations", here) { row ->
                if (row.mistakes.all.size > IN_SIGHT) PlacesRow(row, surahName) else Column(Modifier.padding(vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    QuranText(row.name, QuranTheme.typography.body)
                    Places(row.mistakes, surahName)
                }
            }
            section(if (here.isEmpty()) "By translation" else "In the other translations", elsewhere) { row -> PlacesRow(row, surahName) }
            item(key = "contact") { TellUs(onContact) }
        }
    }
}

/** So many places are read at a glance; a longer list opens on a tap (one Persian text has 391). */
private const val IN_SIGHT = 12

@Composable
private fun PlacesRow(row: MistakeRow, surahName: (Int) -> String) {
    val ayat = if (row.mistakes.ayahCount == 1) "1 ayah" else "${row.mistakes.ayahCount} ayat"
    val surahs = row.mistakes.all.distinctBy { it.first.surah }.size
    ExpandableRow(row.name, if (surahs == 1) ayat else "$ayat in $surahs surahs", icon = null) { Places(row.mistakes, surahName) }
}

private fun LazyListScope.section(title: String, rows: List<MistakeRow>, row: @Composable (MistakeRow) -> Unit) {
    if (rows.isEmpty()) return
    item(key = title) { PageSectionHead(title, Modifier.padding(top = Spacing.xl, bottom = Spacing.s)) }
    items(rows, key = { it.id }) {
        row(it)
        HairlineDivider()
    }
}

/** The places of one translation, by the sort of mistake and then by surah: a surah is easier to find again than one long row of numbers. */
@Composable
private fun Places(mistakes: TranslationMistakes, surahName: (Int) -> String) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        for (kind in MistakeKind.entries) {
            val places = mistakes.all.filter { it.kind == kind }
            if (places.isEmpty()) continue
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(kind.heading, typography.caption.copy(fontWeight = FontWeight.SemiBold))
                places.groupBy { it.first.surah }.forEach { (surah, here) ->
                    val line = buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.text)) { append(surahName(surah)) }
                        append(here.joinToString(", ", prefix = "  ") { if (it.first == it.last) "${it.first.ayah}" else "${it.first.ayah} to ${it.last.ayah}" })
                    }
                    QuranText(line, typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}

/** The first thought in the serif as a calm opening; the reasons open in place. */
@Composable
private fun WhyStillHere() {
    val typography = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        NoWidowText(
            "A wrong translation of the words of Ar-Rahman is a serious matter, and we do not take it lightly. In some translations we know of ayat where the wrong words stand, or where a part is missing.",
            typography.entry,
        )
        Column {
            HairlineDivider()
            ExpandableRow("Why a translation with a mistake is still here", summary = null, icon = null) { REASONS.forEach { NoWidowText(it, typography.body, Modifier.padding(bottom = Spacing.s)) } }
            HairlineDivider()
        }
        NoWidowText("The Arabic (Quran) is not affected by any of this.", typography.body)
    }
}

@Composable
private fun TellUs(onContact: () -> Unit) {
    val typography = QuranTheme.typography
    Column(Modifier.padding(top = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            NoWidowText("If you find a mistake we do not know of, please tell us. JazakAllahu khairan.", typography.body)
            TextButton("Contact us", onContact, atStart = true)
        }
        NoWidowText("Ar-Rahman is the Most Merciful. We hope that He accepts this from us, and we ask Him to forgive us where we fall short.", typography.body)
    }
}

private val REASONS = listOf(
    "We still offer them, because far more in them is sound and beneficial, and they help people understand the Quran in their own language.",
    "We do not correct the words ourselves. They belong to those who translated them, and we could make new mistakes. Instead, we show a notice at every ayah where we know of a mistake, and list them all here. " +
        "Mistakes we find are inshallah reported to the publishers, so that a corrected text can come into the app.",
)
