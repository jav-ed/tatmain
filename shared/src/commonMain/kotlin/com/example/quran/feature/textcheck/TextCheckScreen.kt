package com.example.quran.feature.textcheck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.quran.core.data.TextCheck
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsTextcheckText
import com.example.quran.core.model.translation.TranslationChoice

// A word joiner on both sides of the hyphen, so a line cannot end after "SHA-" (the glue of the shared text only reaches a hyphen between two letters).
private const val SHA_256 = "SHA⁠-⁠256"

private val HOW_IT_IS_CHECKED: String get() = SettingsTextcheckText.how(SHA_256)

/**
 * The proof page (feature SD8). Arabic (Quran), the downloaded files the reader is shown, is held to the final checks of its download again ([com.example.quran.core.data.ArabicCheck]);
 * the text files that came inside the app are compared with the fingerprint the build recorded for each, after it had proved them against the checksum manifest. The answer comes first
 * ([Verdict]), then the files ([FileResults]), then how it is done. A file that differs is said plainly, with both fingerprints, and nothing is repaired.
 * The check runs when the page opens, [check] does the reading. A failed one leads to Contact us with what was found ([onContact]).
 */
@Composable
fun TextCheckScreen(translations: List<TranslationChoice>, check: suspend () -> TextCheck, onContact: (found: String) -> Unit, onBack: () -> Unit) {
    val result by produceState<TextCheck?>(null) { value = check() }
    PageScaffold(title = SettingsTextcheckText.title, onBack = onBack) {
        val checked = result
        if (checked == null) {
            QuranText(SettingsTextcheckText.checkingFiles, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        } else {
            Verdict(checked, onContact)
            FileResults(checked, translations)
        }
        PageSection(SettingsTextcheckText.howTitle) {
            NoWidowText(HOW_IT_IS_CHECKED, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        }
    }
}
