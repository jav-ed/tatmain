package com.example.quran.feature.reader.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.feature.reader.ayah.translation.TranslationLineText
import com.example.quran.core.design.components.loading.rosettePath
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.design.marks.tatmain.TatmainWordmark

/** The card is 360 dp wide at a density of 3, so the picture is 1080 pixels wide on every phone, whatever its screen. */
const val CARD_WIDTH_DP = 360
const val CARD_MIN_HEIGHT_DP = 450
const val CARD_DENSITY = 3f

// The website's lettering of the name closes the card, about as wide as the 11 sp name it replaced (owner, 2026-12-18).
private val SHARE_WORDMARK_WIDTH = 52.dp

/**
 * The card of an ayah (feature P9), drawn as it will be sent: the Arabic as imported, the translation under it when there is one, the place
 * and the credits. It is laid out at its own density and with the system's font size left out, so the picture is the same on every phone and
 * does not grow with the reader's settings. [layer] records what is drawn, and the picture is taken from it with `toImageBitmap`. A long ayah
 * makes the card taller, never narrower.
 */
@Composable
fun ShareCard(content: CardContent, look: CardLook, layer: GraphicsLayer, modifier: Modifier = Modifier, onRecorded: () -> Unit = {}) {
    val typography = QuranTheme.typography
    CompositionLocalProvider(LocalDensity provides Density(CARD_DENSITY, fontScale = 1f)) {
        Column(
            modifier = modifier
                .width(CARD_WIDTH_DP.dp)
                .heightIn(min = CARD_MIN_HEIGHT_DP.dp)
                // Everything below, background included, is what the layer records and what the picture shows.
                .drawWithContent {
                    check(size.height <= MAX_CARD_HEIGHT_PX) { "Image card ${content.passage} reached drawing at ${size.height}px, above the ${MAX_CARD_HEIGHT_PX}px limit" }
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                    onRecorded()
                }
                .background(look.background)
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.size(30.dp)) {
                drawPath(rosettePath(Offset(size.width / 2, size.height / 2), size.minDimension / 2), look.ornament, style = Stroke(1.5.dp.toPx()))
            }
            Spacer(Modifier.height(20.dp))
            content.ayahs.forEachIndexed { index, ayah ->
                if (!content.passage.isSingleAyah) {
                    QuranText(SharedPlacesText.ayah(ayah.ref.ayah), typography.caption.copy(fontSize = 10.sp, textDirection = TextDirection.ContentOrLtr), color = look.ornament)
                    Spacer(Modifier.height(8.dp))
                }
                val size = cardArabicSize(ayah.arabic.length)
                QuranText(
                    ayah.arabic,
                    typography.arabic.copy(fontSize = size.sp, lineHeight = (size * 1.9f).sp),
                    modifier = Modifier.fillMaxWidth(),
                    color = look.text,
                    textAlign = TextAlign.Center,
                )
                val translation = ayah.translation
                if (translation != null) {
                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.width(48.dp).height(1.dp).background(look.ornament.copy(alpha = 0.6f)))
                    Spacer(Modifier.height(18.dp))
                    ayah.notice?.let {
                        CardNotice(it, look)
                        Spacer(Modifier.height(8.dp))
                    }
                    // A translation that has no words for this ayah is said by the notice alone.
                    if (translation.text.isNotBlank()) TranslationLineText(
                        translation.text,
                        translationStyle(translationFace(translation.id), 15f).copy(textDirection = TextDirection.Content),
                        modifier = Modifier.fillMaxWidth(),
                        color = look.secondary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (index < content.ayahs.lastIndex) {
                    Spacer(Modifier.height(22.dp))
                    Box(Modifier.width(48.dp).height(1.dp).background(look.ornament.copy(alpha = 0.6f)))
                    Spacer(Modifier.height(22.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
            QuranText(content.place, typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textDirection = TextDirection.ContentOrLtr), color = look.ornament)
            Spacer(Modifier.height(10.dp))
            cardCredits(content.arabicSource, content.translation).forEach { QuranText(it, typography.caption.copy(fontSize = 9.sp, textDirection = TextDirection.ContentOrLtr), color = look.secondary, textAlign = TextAlign.Center) }
            Spacer(Modifier.height(10.dp))
            TatmainWordmark(look.ornament, SHARE_WORDMARK_WIDTH)
        }
    }
}

@Composable
private fun CardNotice(line: String, look: CardLook) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(LucideIcons.CircleAlert, look.ornament, size = 13.dp)
        QuranText(line, QuranTheme.typography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textDirection = TextDirection.ContentOrLtr), color = look.ornament)
    }
}
