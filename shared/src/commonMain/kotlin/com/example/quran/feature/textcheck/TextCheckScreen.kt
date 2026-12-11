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
import com.example.quran.core.model.TranslationChoice

// A word joiner on both sides of the hyphen, so a line cannot end after "SHA-" (the glue of the shared text only reaches a hyphen between two letters).
private const val SHA_256 = "SHA⁠-⁠256"

private const val HOW_IT_IS_CHECKED =
    "When the app was built, each text file got a fingerprint ($SHA_256): a code that changes if even one letter changes. " +
        "Here your app reads its files again and compares them with those fingerprints. The source of the text is named on the sources page."

/**
 * The proof page (feature SD8): the files that hold the Quran text and its translations are read from inside the app now and
 * compared with the fingerprint the build recorded for each, after it had proved them against the checksum manifest. The answer comes first
 * ([Verdict]), then the files ([FileResults]), then how it is done. A file that differs is said plainly, with both fingerprints, and nothing is repaired.
 * The check runs when the page opens, [check] does the reading.
 */
@Composable
fun TextCheckScreen(translations: List<TranslationChoice>, check: suspend () -> TextCheck, onBack: () -> Unit) {
    val result by produceState<TextCheck?>(null) { value = check() }
    PageScaffold(title = "Check the text", onBack = onBack) {
        val checked = result
        if (checked == null) {
            QuranText("Checking the files…", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        } else {
            Verdict(checked)
            FileResults(checked, translations)
        }
        PageSection("How this is checked") {
            NoWidowText(HOW_IT_IS_CHECKED, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        }
    }
}
