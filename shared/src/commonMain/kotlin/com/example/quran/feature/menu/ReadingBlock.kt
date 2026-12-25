package com.example.quran.feature.menu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isNarrowScreen
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.words.PageNames
import com.example.quran.core.model.words.ReadingWords
import com.example.quran.resources.Res
import com.example.quran.resources.overview_dusk
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ReadingBlock(reading: ReadingPlace, onOpenQuran: () -> Unit) {
    val colors = QuranTheme.colors
    val deep = colors.heroDeep
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = if (colors.isDark) Modifier else Modifier.clip(RoundedCornerShape(bottomStart = Spacing.xl, bottomEnd = Spacing.xl))
    Box(shape.fillMaxWidth().background(deep)) {
        // Keep the minarets away from the words, including when the page reads from right to left.
        Box(Modifier.matchParentSize().graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
            Image(painterResource(Res.drawable.overview_dusk), null, Modifier.matchParentSize(),
                alignment = BiasAbsoluteAlignment(1f, .35f), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize()
                .background(Brush.horizontalGradient(0f to deep.copy(alpha = .94f), .45f to deep.copy(alpha = .62f), .8f to deep.copy(alpha = .04f)))
                .background(Brush.verticalGradient(0f to deep, .23f to deep.copy(alpha = .02f), .59f to deep.copy(alpha = .12f),
                    1f to if (colors.isDark) colors.background else deep)))
        }
        Column {
            Resume(reading)
            ReadingProgress(reading.progress)
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenQuran)
                    .heightIn(min = Spacing.controlHeight).padding(horizontal = Spacing.pageSide, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                QuranMark()
                QuranText(PageNames.ALL_SURAHS, QuranTheme.typography.compactEntry, Modifier.weight(1f), color = colors.onHero)
                LucideIcon(LucideIcons.ChevronRight, colors.heroOrnament, size = IconSize.inline)
            }
        }
    }
}

@Composable
private fun Resume(reading: ReadingPlace) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val stacked = isLargeText() || isNarrowScreen()
    val name = type.brand.copy(fontSize = 46.sp, lineHeight = 52.sp)
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = reading.onOpen)
            .padding(horizontal = Spacing.pageSide, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        QuranText(if (reading.position == null) ReadingWords.START else ReadingWords.CONTINUE, type.label, color = colors.heroOrnament)
        if (stacked) {
            FitText(reading.name, name, color = colors.onHero)
            FitText(reading.arabicName, type.surahTitle, Modifier.offset(y = -Spacing.m), color = colors.heroOrnament)
        } else {
            Row(Modifier.fillMaxWidth(.83f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                FitText(reading.name, name, Modifier.weight(.55f, fill = false), color = colors.onHero)
                FitText(reading.arabicName, type.surahTitle, Modifier.weight(.45f, fill = false).offset(y = -Spacing.s), color = colors.heroOrnament)
            }
        }
        reading.position?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                QuranText(it, type.body, Modifier.weight(1f, fill = false), color = colors.onHero)
                LucideIcon(LucideIcons.ArrowRight, colors.onHero, size = IconSize.inline)
            }
        }
    }
}

@Composable
private fun ReadingProgress(progress: Float) {
    val colors = QuranTheme.colors
    Canvas(Modifier.padding(horizontal = Spacing.pageSide).fillMaxWidth().height(Spacing.xs)) {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val start = Offset(if (rtl) size.width else 0f, center.y)
        val stop = Offset(size.width - start.x, center.y)
        drawLine(colors.onHero.copy(alpha = .28f), start, stop, 1.dp.toPx())
        if (progress > 0f) {
            val point = start + (stop - start) * progress
            drawLine(colors.heroOrnament, start, point, 2.dp.toPx())
            drawCircle(colors.heroOrnament, 3.dp.toPx(), point)
        }
    }
}
