package com.example.quran.feature.settings.about.credits.people

import androidx.compose.runtime.Composable
import com.example.quran.core.credits.tree.ReciterCredit
import com.example.quran.core.design.components.rows.PortraitRow
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme

/** One reciter in a list of the credits: the face (a photograph or the mark), the name, the [caption] under it and the chevron that says the page of that reciter's credits opens. */
@Composable
fun ReciterCreditRow(credit: ReciterCredit, caption: String, onClick: () -> Unit) {
    PortraitRow(credit.reciter.name, onClick, portrait = { ReciterPortrait(credit.reciter, it) }) {
        NoWidowText(caption, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}
