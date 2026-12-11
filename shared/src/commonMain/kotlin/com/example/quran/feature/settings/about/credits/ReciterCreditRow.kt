package com.example.quran.feature.settings.about.credits

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.credits.tree.ReciterCredit
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme

/** One reciter in a list of the credits: the face (a photograph or the mark), the name, the [caption] under it and the chevron that says the page of that reciter's credits opens. */
@Composable
fun ReciterCreditRow(credit: ReciterCredit, caption: String, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        ReciterPortrait(credit.reciter, FACE)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameText(credit.reciter.name, typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText(caption, typography.caption, color = colors.textSecondary)
        }
        LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = 24.dp)
    }
}

/** The face of a row, the size of the faces on the reciters page. */
private val FACE = 48.dp
