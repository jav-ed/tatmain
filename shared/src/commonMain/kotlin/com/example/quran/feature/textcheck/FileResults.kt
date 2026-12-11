package com.example.quran.feature.textcheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.data.ArabicCheck
import com.example.quran.core.data.FileCheck
import com.example.quran.core.data.TextCheck
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.TranslationChoice

// The tick of a file that matches says it in words for a screen reader, as the line "Matches the recorded fingerprint" did before the tick took its place.
private const val MATCHES = "Matches the recorded fingerprint"

/**
 * Arabic (Quran) first, then the files that came inside the app: the other script, the tables, the translations. A file that differs stands first and apart from the ones that match, so the reader does not have to look for it.
 * A file that matches is its name with a tick and its fingerprint under it; one that differs is said plainly with both fingerprints.
 */
@Composable
internal fun FileResults(checked: TextCheck, translations: List<TranslationChoice>) {
    PageSection("Arabic (Quran)") { ArabicRow(checked.arabic) }
    val (differing, matching) = checked.files.sortedBy { order(it.path) }.partition { !it.matches }
    if (differing.isNotEmpty()) {
        PageSection("The files that differ") { Rows(differing) { DifferRow(it, labelOf(it.path, translations)) } }
    }
    if (matching.isNotEmpty()) {
        PageSection(if (differing.isEmpty()) "Inside the app" else "The files that match") { Rows(matching) { MatchRow(it, labelOf(it.path, translations)) } }
    }
}

// No fingerprint stands here, as there is none to compare: the row says what was looked at, and its tick or cross is read out in those words.
@Composable
private fun ArabicRow(arabic: ArabicCheck) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val (name, said) = when (arabic) {
        is ArabicCheck.Whole -> "Downloaded from Tanzil" to "Every surah has its number of ayat, and Tanzil's notice is there."
        is ArabicCheck.Broken -> "Downloaded from Tanzil" to "It did not pass the check."
        ArabicCheck.NotOnPhone -> "Not on this phone yet" to "It is checked once it has been downloaded."
    }
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            NameText(name, typography.body, Modifier.weight(1f))
            when (arabic) {
                is ArabicCheck.Whole -> LucideIcon(LucideIcons.Check, colors.accent)
                is ArabicCheck.Broken -> LucideIcon(LucideIcons.X, colors.text)
                ArabicCheck.NotOnPhone -> Unit
            }
        }
        NoWidowText(said, typography.caption, color = colors.textSecondary)
    }
}

// The rows and the hairlines between them are one list with no gap of the section's own, which spaces its children.
@Composable
private fun Rows(files: List<FileCheck>, row: @Composable (FileCheck) -> Unit) {
    Column {
        files.forEachIndexed { index, file ->
            row(file)
            if (index < files.lastIndex) HairlineDivider()
        }
    }
}

@Composable
private fun MatchRow(file: FileCheck, label: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            NameText(label, QuranTheme.typography.body, Modifier.weight(1f))
            LucideIcon(LucideIcons.Check, QuranTheme.colors.accent, Modifier.semantics { contentDescription = MATCHES })
        }
        Fingerprint(file.actual, caption = "In the app", captionShown = false)
    }
}

@Composable
private fun DifferRow(file: FileCheck, label: String) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            NameText(label, typography.body.copy(fontWeight = FontWeight.SemiBold), Modifier.weight(1f))
            LucideIcon(LucideIcons.X, colors.text)
        }
        QuranText("DIFFERS from the recorded fingerprint", typography.label, color = colors.text)
        Fingerprint(file.actual, caption = "In the app", captionShown = true)
        Fingerprint(file.recorded, caption = "Recorded", captionShown = true)
    }
}

// The other script first, then the tables, then the translations.
private fun order(path: String): Int = when (path) {
    "hafs-nastaleeq.json" -> 2
    "indopak-quranwbw.txt" -> 3
    "quran-data.xml" -> 4
    else -> 5
}

// What a file is, in words. A path that is not known here is shown as it is, never hidden.
private fun labelOf(path: String, translations: List<TranslationChoice>): String = when {
    path == "hafs-nastaleeq.json" -> "Arabic text in the Indo-Pak script"
    path == "indopak-quranwbw.txt" -> "Arabic text in the Indo-Pak script, with its signs"
    path == "quran-data.xml" -> "Surah and page tables"
    path.startsWith("translations/") -> {
        val id = path.removePrefix("translations/").removeSuffix(".txt")
        translations.firstOrNull { it.id == id }?.let { "Translation: ${it.label}" } ?: path
    }
    else -> path
}
