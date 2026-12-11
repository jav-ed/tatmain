package com.example.quran.feature.textcheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

private const val GROUP = 8
private const val GROUPS_PER_LINE = 4
private val DIGIT_SIZE = 12.sp
private val DIGIT_LINE = 17.sp

/**
 * A fingerprint of 64 hex digits as two lines of four groups of eight, in a face where every digit has one width (Figtree has none for letters), so that two fingerprints can be read against each
 * other digit under digit. A screen reader and a test get the whole string with its [caption] ("In the app: ..."), as one thing. [captionShown] puts the caption over the digits, for the file that differs,
 * where two fingerprints stand together; under a file that matches it would only repeat what the tick says.
 */
@Composable
internal fun Fingerprint(hex: String, caption: String, captionShown: Boolean, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val lines = hex.chunked(GROUP).chunked(GROUPS_PER_LINE).joinToString("\n") { it.joinToString(" ") }
    Column(modifier.clearAndSetSemantics { text = AnnotatedString("$caption: $hex") }, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (captionShown) QuranText(caption, typography.caption, color = colors.textSecondary)
        QuranText(lines, typography.caption.copy(fontFamily = FontFamily.Monospace, fontSize = DIGIT_SIZE, lineHeight = DIGIT_LINE), color = colors.textSecondary)
    }
}
