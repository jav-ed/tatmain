package com.example.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.MarkCanvas
import com.example.quran.core.design.marks.MarkKind
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMark
import com.example.quran.core.design.marks.emblems.EmblemMedallion
import com.example.quran.core.design.marks.markOf
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.design.typography.typography

/**
 * The nine emblems of the duas on their own, at the sizes the pages use them, so that the offscreen driver can look at them (`emblems: on`, see desktop_Setup.md): plain on the page at 24 dp, in their medallion
 * on a card at 40 dp, and large at 96 dp with their names, in the order of the first page of the duas. They draw themselves on when the picture opens and the clock is driven by hand like the splash's,
 * so `wait: 900` and then `shot:` shows them at rest and `filmstrip.py` shows any moment of the drawing. On a phone the debug build shows the same page (EmblemsPreviewActivity), and like every page
 * it keeps clear of the system bars; the desktop has no bars, so the pictures of the driver are the same.
 */
@Composable
fun EmblemsPreview(settings: ReadingSettings, platform: PlatformServices) {
    QuranTheme(settings.themeFor(platform.systemIsDark()), settings.typography()) {
        CompositionLocalProvider(LocalSystemReducesMotion provides platform.systemReducesMotion()) {
            val colors = QuranTheme.colors
            Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Caption("24 dp, on the page")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    EmblemKind.entries.forEach { EmblemMark(it, 24.dp, behind = colors.background, drawOn = true) }
                }
                Caption("40 dp, in the medallion, on a card")
                Column(Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(16.dp)).padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    EmblemKind.entries.chunked(5).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) { line.forEach { EmblemMedallion(it, 40.dp, drawOn = true) } }
                    }
                }
                Caption("96 dp, on the page")
                EmblemKind.entries.chunked(3).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        line.forEach { kind ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                EmblemMark(kind, 96.dp, behind = colors.background, drawOn = true)
                                Caption(kind.name)
                            }
                        }
                    }
                }
                // The marks of the reciters go through the same drawing, so they stand here to be seen next to the emblems.
                Caption("The eight marks of the reciters, 40 dp, the same drawing")
                MarkKind.entries.chunked(4).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        line.forEach { MarkCanvas(markOf(it), 40.dp, behind = colors.background, ornament = colors.ornament, drawOn = true) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Caption(text: String) = QuranText(text, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
