package com.example.quran.entries.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.quran.core.app.AppState
import com.example.quran.core.design.components.loading.QuranTextPart
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.reader.ayah.rememberSavedAyahs
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.reader.ayah.AyahInColumn
import com.example.quran.feature.reader.ayah.translation.TranslationLine
import com.example.quran.feature.reader.ayah.translation.shownTranslations
import kotlin.math.roundToInt

/** Where an ayah stands in the view: the one that is recited, or the one after it, which is only the context that follows. The face has no ayah before it: the controls and the doors come first (owner's pick "B tight", 2026-12-11). */
private enum class LensRole(private val descriptionWords: () -> String) {
    Now({ PlayerControlsText.reciting }),
    After({ PlayerControlsText.afterThis });

    val description: String get() = descriptionWords()
}

/**
 * The ayah that is recited with the one after it, as the face of the player sheet shows them: in the script and with the translations the reader chose, the text exactly as imported, laid out as
 * the reader lays it out ([ReaderLayout]). It lives here because the features never import each other: the player is handed this and never holds Quran text, the way the duas are handed theirs. The ayah that is
 * recited has the reader's own mark for it, the soft wash and the bar of the accent, so what the listener learned there reads here; the ones around it are smaller and quieter. [onNow] is told where the
 * ayah that is recited stands (its top and its height, in pixels), so the face can keep it in view. The text is cut nowhere: a long ayah is as long as it is and the face scrolls.
 */
@Composable
internal fun PlayerAyahLens(app: AppState.Ready, ayah: AyahRef, onNow: (top: Int, height: Int) -> Unit) = QuranTextPart(app.text) { quran ->
    val savedAyahs = rememberSavedAyahs(app.favorites, app.metadata)
    val settings = app.settings
    val translations = shownTranslations(app, explained = false)
    val arabic = quran.arabicIn(settings.arabicFont.script).surah(ayah.surah)
    val texts = translations.textsOf(app, ayah.surah)
    Column(Modifier.fillMaxWidth()) {
        for (number in ayah.ayah..ayah.ayah + 1) {
            // The last ayah has none after it.
            if (number > arabic.size) continue
            val role = if (number == ayah.ayah) LensRole.Now else LensRole.After
            LensAyah(
                role = role,
                number = number,
                arabic = arabic[number - 1],
                translations = translations.linesOf(texts, number - 1),
                layout = settings.layout,
                digits = settings.digits,
                saved = savedAyahs.contains(AyahRef(ayah.surah, number)),
                // A stable identity for automation, as the reader's ayat have ("reader-ayah-2:34").
                modifier = Modifier.testTag("player-ayah-${ayah.surah}:$number").then(if (role == LensRole.Now) Modifier.onGloballyPositioned { onNow(it.positionInParent().y.roundToInt(), it.size.height) } else Modifier),
            )
        }
    }
}

@Composable
private fun LensAyah(role: LensRole, number: Int, arabic: String, translations: List<TranslationLine>, layout: ReaderLayout, digits: NumberDigits, saved: Boolean, modifier: Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val now = role == LensRole.Now
    // The ayah after the one that is recited is context: a size smaller, in the quieter ink. The marker of the Arabic follows the size of its text.
    val arabicStyle = if (now) typography.arabic else typography.arabic.scaled(AROUND_ARABIC)
    val arabicColor = if (now) colors.text else colors.textSecondary
    val lines = if (now) translations else translations.map { TranslationLine(it.slot, it.name, it.style.scaled(AROUND_TRANSLATION)) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (now) Modifier.reciting(colors.highlight, colors.accent) else Modifier)
            .semantics { stateDescription = role.description }
            .padding(horizontal = Spacing.l, vertical = if (now) Spacing.l else Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        // The layout is the reader's own: a sheet is one column wide, so side by side is stacked, as the reader stacks it on a narrow screen.
        AyahInColumn(layout, number, arabic, lines, digits, saved, arabicStyle, arabicColor)
    }
}

// The same look as the ayah that is recited in the reader (AyahRow): a soft shape on the paper, inset from the edges, with the accent bar on its start edge that stops short of the rounded corners.
private fun Modifier.reciting(wash: Color, bar: Color): Modifier = drawBehind {
    val inset = WASH_INSET.toPx()
    val air = WASH_AIR.toPx()
    val corner = CornerRadius(WASH_CORNER.toPx())
    val shapeSize = Size(size.width - 2 * inset, (size.height - 2 * air).coerceAtLeast(0f))
    drawRoundRect(wash, Offset(inset, air), shapeSize, corner)
    val barHeight = (shapeSize.height - 2 * corner.x).coerceAtLeast(0f)
    drawRoundRect(bar, Offset(inset, air + (shapeSize.height - barHeight) / 2), Size(BAR_WIDTH.toPx(), barHeight), CornerRadius(BAR_WIDTH.toPx() / 2))
}

private fun TextStyle.scaled(factor: Float) = copy(fontSize = fontSize * factor, lineHeight = lineHeight * factor)

private const val AROUND_ARABIC = 0.8f
private const val AROUND_TRANSLATION = 0.85f
private val WASH_INSET = 6.dp
private val WASH_AIR = 4.dp
private val WASH_CORNER = 14.dp
private val BAR_WIDTH = 3.dp
