package com.example.quran.core.design.scene.choice.gallery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.sidewaysScrollFade
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.BackgroundGroup
import com.example.quran.core.scene.ScenePicture

@Composable
fun BackgroundStrip(picture: ScenePicture, selection: BackgroundSelection, sky: SkyNow) {
    val group = BackgroundGroup.of(picture)
    Row(Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        QuranText(group.title, QuranTheme.typography.entry, modifier = Modifier.weight(1f).semantics { heading() })
        TextButton("View all", { selection.expanded.value = true }, Modifier.heightIn(min = Spacing.touchTarget))
    }
    // Fit a whole group where possible. At larger type sizes start with the choice in view.
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Spacing.l)) {
        val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
        val count = group.pictures.size
        val gap = Spacing.s
        val cell = (maxWidth - gap * (count - 1)) / count
        val fits = cell >= 58.dp * scale
        val width = if (fits) cell.coerceAtMost(104.dp) else 82.dp * scale
        val before = if (width * 2 + gap <= maxWidth) 1 else 0
        val index = (group.pictures.indexOf(picture) - before).coerceAtLeast(0)
        val start = with(LocalDensity.current) { (width + gap).roundToPx() * index }
        key(picture, width) {
            val scroll = rememberScrollState(start)
            val row = if (fits) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().sidewaysScrollFade(scroll).horizontalScroll(scroll)
            Row(row,
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                group.pictures.forEach { item ->
                    val tile = if (fits && cell <= 104.dp) Modifier.weight(1f) else Modifier.width(width)
                    BackgroundTile(item, selection, sky, tile, .68f * scale / scale.coerceAtMost(1.3f))
                }
            }
        }
    }
    if (!selection.expanded.value) CatalogueNotice(selection)
}

@Composable
fun BoxScope.BackgroundGallery(selection: BackgroundSelection, sky: SkyNow, height: Dp, first: @Composable () -> Unit = {}) {
    val open = selection.expanded.value
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = open, onBackCompleted = selection::dismiss)
    SheetHost(open, selection::dismiss) {
        SheetSurface(modifier = Modifier.semantics { paneTitle = "All backgrounds" }, maxHeight = height * .88f, scrolls = false) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                QuranText("Backgrounds", QuranTheme.typography.title, modifier = Modifier.weight(1f).semantics { heading() })
                IconSymbolButton(LucideIcons.X, "Close backgrounds", selection::dismiss, Modifier.size(Spacing.touchTarget))
            }
            BackgroundGrid(selection, sky, first = first)
        }
    }
}

/** A single vertical scroll, also used in the voice player's dark panel. No nested scrolling rows. */
@Composable
internal fun BackgroundGrid(
    selection: BackgroundSelection, sky: SkyNow, dark: Boolean = false, first: @Composable () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = isLargeText() || maxWidth < 280.dp
        val ink = if (dark) Dusk.ink else QuranTheme.colors.text
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            first()
            CatalogueNotice(selection)
            BackgroundGroup.entries.forEach { group ->
                QuranText(group.title, QuranTheme.typography.entry, color = ink,
                    modifier = Modifier.padding(top = Spacing.s).semantics { heading() })
                val columns = when {
                    narrow -> 2
                    group.pictures.size == 4 && this@BoxWithConstraints.maxWidth >= 320.dp -> 4
                    else -> 3
                }
                group.pictures.chunked(columns).forEach { pictures ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        pictures.forEach { picture ->
                            BackgroundTile(picture, selection, sky, Modifier.weight(1f), if (columns == 4) .68f else .78f, dark)
                        }
                        repeat(columns - pictures.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
