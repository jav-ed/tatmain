package com.example.quran.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** The drop and the swipe both bring this page. Keep the two exits in reach as the contents scroll. */
@Composable
fun MainMenuScreen(
    reading: ReadingPlace,
    onOpenQuran: () -> Unit,
    sections: List<MenuSection>,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().drawBehind {
                    if (scroll.canScrollBackward) {
                        val edge = size.height - HAIRLINE.toPx() / 2
                        drawLine(colors.divider, Offset(0f, edge), Offset(size.width, edge), HAIRLINE.toPx())
                    }
                }.padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolButton(MenuWords.HOME, onOpenHome, Modifier.size(Spacing.touchTarget)) {
                    LucideIcon(LucideIcons.House, colors.accent, size = IconSize.action)
                }
                FitText(
                    MenuWords.TITLE, QuranTheme.typography.entry,
                    Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center,
                )
                SymbolButton("Settings", onOpenSettings, Modifier.size(Spacing.touchTarget)) {
                    LucideIcon(LucideIcons.Settings, colors.text, size = IconSize.action)
                }
            }
            MenuBody(
                reading, onOpenQuran, sections,
                Modifier.verticalScroll(scroll).padding(bottom = Spacing.xl),
            )
        }
    }
}

object MenuWords {
    const val TITLE = "All features"
    const val HOME = "Home"
}
