package com.example.quran.core.contact.report

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import com.example.quran.core.contact.AddressCopy
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.NoMailNotice
import com.example.quran.core.contact.rememberMailOpener
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.rememberCopyFeedback
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SettingsAboutReportText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText

/** The row that opens it, in the actions of an ayah and under what is heard. */
val SOMETHING_WRONG: String get() = SettingsAboutReportText.door

/** The name of the sheet and of the page. */
val WHAT_IS_WRONG: String get() = SettingsAboutReportText.title

/** The sheet over the reader, for the ayah that was held. */
@Composable
fun ReportSheet(place: ReportPlace, facts: ReportFacts, onClose: () -> Unit) {
    SheetSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                QuranText(WHAT_IS_WRONG, QuranTheme.typography.title)
                QuranText("${place.words} · ${place.surahName}", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
        }
        ReportReasons(place, facts)
    }
}

/**
 * The page of the player. It keeps the ayah that was heard when it was opened, because the recitation goes on, and the arrows lead to one before it: what is wrong is often noticed when it is over.
 * [lacking] says whether the app knows already that an ayah has no translation in this reading, so nobody writes about it in vain.
 */
@Composable
fun ReportHeard(start: ReportPlace, ayat: IntRange, facts: ReportFacts, lacking: (ayah: Int) -> Boolean) {
    var ayah by remember { mutableStateOf(start.ayah) }
    val place = start.copy(ayah = ayah)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                QuranText(place.words, QuranTheme.typography.compactEntry)
                QuranText(place.surahName, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            }
            ayah?.let { now ->
                if (now > ayat.first) IconSymbolButton(LucideIcons.ChevronLeft, SettingsAboutReportText.ayahBefore, { ayah = now - 1 })
                if (now < ayat.last) IconSymbolButton(LucideIcons.ChevronRight, SettingsAboutReportText.ayahAfter, { ayah = now + 1 })
            }
        }
        if (ayah?.let(lacking) == true) NoWidowText(SettingsAboutReportText.knownLacking, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        ReportReasons(place, facts)
    }
}

/** One touch on a reason opens the reader's email app with the finished letter. Without one, the letter and the address can be copied. */
@Composable
private fun ReportReasons(place: ReportPlace, facts: ReportFacts) {
    val opener = rememberMailOpener()
    var last by remember { mutableStateOf<MailDraft?>(null) }
    RowGroup(null) {
        ReportReason.entries.forEach { reason ->
            row { ReasonRow(reason.label) { reportDraft(reason, place, facts).let { last = it; opener.open(it) } } }
        }
    }
    val letter = last
    if (opener.failed && letter != null) {
        NoMailNotice()
        CopyLetter(letter)
        AddressCopy(Modifier.fillMaxWidth(), inline = true)
    } else {
        NoWidowText(SettingsAboutReportText.letterReady, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}

@Composable
private fun ReasonRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = SettingsAboutContactText.writeToUs, onClick = onClick).heightIn(min = Spacing.touchTarget).padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        QuranText(label, QuranTheme.typography.body, Modifier.weight(1f))
        RowChevron()
    }
}

@Composable
private fun CopyLetter(letter: MailDraft) {
    // The one plain-text clipboard call that every target has in common code, as in the reader.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by rememberCopyFeedback()
    TextButton(if (copied) SharedActionsText.copied else SettingsAboutReportText.copyLetter, {
        clipboard.setText(AnnotatedString("${letter.subject}\n\n${letter.body}"))
        copied = true
    }, atStart = true)
}
