package com.example.quran.feature.settings.about.credits.olive

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.statusBarInsets
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.language.words.SharedPagesText

/**
 * A page that opens under the olive tree: [paint] draws the crown behind [head], which may hold words on the sky, and [content] follows on the paper, its first line reaching a little
 * into the fading picture. With [closes] the meadow under the tree ends the page. The painting runs under the status bar and to every edge, the words keep the reading column. "Back" stays
 * on top: light on the sky, and under a plain bar with the [title] once the picture has gone.
 */
@Composable
internal fun OlivePage(
    title: String,
    onBack: () -> Unit,
    closes: Boolean,
    /** How far above its lower edge the picture has become too pale for a light "Back". The plain bar is there by then. */
    paleFor: (page: Dp) -> Dp,
    paint: DrawScope.(tree: OliveTree, drift: Float) -> Unit,
    head: @Composable (page: Dp) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tree = rememberOliveTree()
    val scroll = rememberScrollState()
    // The tree stays behind a little while the page moves on, so it stands farther away than the words. It follows the finger, and keeps still for a reader who wants no motion.
    val lag = if (LocalSystemReducesMotion.current) 0f else TREE_LAG
    var headHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize().background(QuranTheme.colors.background)) {
        val page = maxWidth
        Column(Modifier.fillMaxSize().verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().onSizeChanged { headHeight = it.height }.clipToBounds().drawBehind { paint(tree, scroll.value * lag) }, contentAlignment = Alignment.TopCenter) {
                Column(readingRoom()) {
                    Spacer(Modifier.windowInsetsPadding(statusBarInsets()).height(BAR))
                    Column(Modifier.fillMaxWidth().goesBefore(scroll)) { head(page) }
                }
            }
            Column(readingRoom().pulledUp(CONTENT_RISES), content = content)
            if (closes) Spacer(Modifier.fillMaxWidth().height(meadowRoom(page)).clipToBounds().drawBehind { with(tree) { meadow() } })
            else Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(Spacing.xl))
        }
        // Once the meadow stands behind the navigation bar the strip of paper there has given way, and the buttons are light on it.
        val meadow = if (closes) with(LocalDensity.current) { meadowRoom(page).toPx() } else 0f
        val paper: () -> Float = remember(scroll, meadow) { { if (meadow == 0f) 1f else ((scroll.maxValue - scroll.value) / meadow - .5f).div(.25f).coerceIn(0f, 1f) } }
        val overMeadow by remember(paper) { derivedStateOf { paper() < .5f } }
        PaperFoot(paper, Modifier.align(Alignment.BottomCenter))
        OliveBar(title, onBack, scroll, headHeight, paleFor(page), navigationIsDark = overMeadow || QuranTheme.colors.isDark)
    }
}

/** Paper behind the navigation bar with a soft upper edge: rows that ran on behind three buttons made both unreadable. A phone without such a bar has none. */
@Composable
private fun PaperFoot(shown: () -> Float, modifier: Modifier) {
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (bar == 0.dp) return
    val paper = QuranTheme.colors.background
    Box(modifier.fillMaxWidth().height(bar + FOOT_FADES).drawBehind {
        drawRect(Brush.verticalGradient(0f to paper.copy(alpha = 0f), FOOT_FADES.toPx() / size.height to paper), alpha = shown())
    })
}

@Composable
private fun OliveBar(title: String, onBack: () -> Unit, scroll: ScrollState, headHeight: Int, pale: Dp, navigationIsDark: Boolean) {
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    // The bar has come in before the pale end of the picture reaches it: in a light theme "Back" would be lost there.
    val from = headHeight - with(density) { (BAR + pale + BAR_COMES_OVER).toPx() } - statusBarInsets().getTop(density)
    val way = with(density) { BAR_COMES_OVER.toPx() }
    // Read where it is drawn, so scrolling composes nothing. Before the first layout the picture has no height yet, and the bar is not there.
    val shown: () -> Float = remember(scroll, from, way) { { if (headHeight == 0) 0f else ((scroll.value - from) / way).coerceIn(0f, 1f) } }
    val onPaper by remember(shown) { derivedStateOf { shown() > .5f } }
    SystemBarsFor(isDark = if (onPaper) colors.isDark else true, navigationIsDark = navigationIsDark)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        // A tap on the bar must not reach the row that has scrolled under it.
        val holds = if (onPaper) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier
        Box(Modifier.matchParentSize().graphicsLayer { alpha = shown() }.background(colors.background).then(holds))
        Column(Modifier.widthIn(max = Spacing.readingColumn).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).windowInsetsPadding(statusBarInsets())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                IconSymbolButton(LucideIcons.ChevronLeft, SharedPagesText.back, onBack, tint = if (onPaper) colors.text else OliveTree.INK)
                QuranText(title, QuranTheme.typography.title, Modifier.weight(1f).padding(horizontal = Spacing.s).graphicsLayer { alpha = shown() })
            }
            HairlineDivider(Modifier.graphicsLayer { alpha = shown() })
        }
    }
}

@Composable
private fun readingRoom(): Modifier =
    Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = Spacing.pageSide)

/** The words on the sky fade out line by line before they reach "Back" and the clock, which stand on the picture without a bar of their own. It only draws, nothing is measured or composed. */
private fun Modifier.goesBefore(scroll: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        // The words begin where the room of the bar ends, so that line has gone down by as much as the page was moved.
        val barEnds = scroll.value.toFloat()
        if (barEnds > 0f) drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = barEnds - WORDS_FADE.toPx(), endY = barEnds), blendMode = BlendMode.DstIn)
    }

/** Moves a part of the page up over the one before it, and everything after it too, so no gap is left where it would have ended. */
private fun Modifier.pulledUp(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val rise = by.roundToPx()
    layout(placeable.width, (placeable.height - rise).coerceAtLeast(0)) { placeable.place(0, -rise) }
}

/** The room of the bar with "Back" under the status bar. */
internal val BAR = 52.dp

/** How far the first line on the paper reaches into the end of the picture, where the picture is paper already. */
private val CONTENT_RISES = 28.dp

/** The soft edge above the paper behind the navigation bar. */
private val FOOT_FADES = 20.dp

/** The height in which a line on the sky goes. "Back" itself ends as far above the end of its bar. */
private val WORDS_FADE = 16.dp

private const val TREE_LAG = .22f
private val BAR_COMES_OVER = 40.dp
