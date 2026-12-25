package com.example.quran.feature.reader.ayah.notice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.Translation
import com.example.quran.feature.reader.actions.ActionRow
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.translations.mistakes.WHY_IT_IS_STILL_HERE
import com.example.quran.core.translations.mistakes.explainedAt

/** What opens behind "Why?" at an ayah: what is wrong there, why the text is offered all the same, and ways on. [translation] is its name, [onUpdate] leads to a newer version that waits, or is null when there is none. */
@Composable
internal fun MistakeSheet(here: MistakeHere, translation: String, onUpdate: (() -> Unit)?, onCompare: () -> Unit, onAllMistakes: () -> Unit, onClose: () -> Unit) {
    val typography = QuranTheme.typography
    SheetSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                QuranText("A known mistake", typography.title, Modifier.semantics { heading() })
                QuranText("Ayah ${here.ref} · $translation", typography.caption, color = QuranTheme.colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, "Close", onClose)
        }
        NoWidowText("${here.mistake.explainedAt(here.ref)} Arabic (Quran) is not affected.", typography.body)
        QuranTheme.parts.sectionHeading("Why it is still here", Modifier.padding(top = Spacing.m).semantics { heading() })
        NoWidowText(WHY_IT_IS_STILL_HERE, typography.body)
        RowGroup(null, Modifier.fillMaxWidth()) {
            if (onUpdate != null) row { ActionRow("Get the newer version", onUpdate) { SheetIcon(LucideIcons.RefreshCw) } }
            row { ActionRow("Read this ayah in other translations", onCompare) { SheetIcon(LucideIcons.Languages) } }
            row { ActionRow("All known mistakes", onAllMistakes) { SheetIcon(LucideIcons.ListChecks) } }
        }
    }
}

@Composable
private fun SheetIcon(icon: ImageVector) = LucideIcon(icon, QuranTheme.colors.accent, size = IconSize.action)

/** The mistake we know of at [ref] in the translation [id]: from [shown] when it is on the page, else read from the text, for a translation that only the search brought there. */
@Composable
internal fun rememberMistake(id: String, ref: AyahRef, shown: Translation?, load: suspend (id: String) -> Translation): MistakeHere? {
    val read by produceState<Translation?>(null, id, shown == null) { value = if (shown == null && id.isNotEmpty()) load(id) else null }
    return (shown ?: read)?.mistakes?.at(ref)?.let { MistakeHere(id, ref, it) }
}
