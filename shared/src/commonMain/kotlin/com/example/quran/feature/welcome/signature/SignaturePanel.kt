package com.example.quran.feature.welcome.signature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.signature.SIGNATURE_ASPECT
import com.example.quran.core.design.signature.SignatureArtwork
import com.example.quran.core.design.signature.TatmainName
import com.example.quran.core.design.signature.TatmainReflection
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.model.words.BrandName
import com.example.quran.core.model.Quran

/** The art has its own bounds and clock. The words of Ar-Rahman always stand still. */
@Composable
internal fun SignaturePanel(
    scene: WelcomeScene,
    quran: Quran?,
    modifier: Modifier = Modifier,
    replay: Int? = null,
) {
    var inView by remember { mutableStateOf(false) }
    val playback = rememberSignaturePlayback(scene, inView)
    LaunchedEffect(replay) { if (replay != null && replay > 0) playback.replay() }
    Layout(modifier = modifier.background(scene.base), content = {
        Box(Modifier.fillMaxWidth()) {
            SignatureArtwork(scene, Modifier.fillMaxWidth().onGloballyPositioned {
                inView = !it.boundsInWindow().isEmpty
            }.drawWithCache {
                // A reduced illustration meets the paper gradually at the sides.
                val clear = scene.base.copy(alpha = 0f)
                val edges = Brush.horizontalGradient(0f to scene.base, .13f to clear, .87f to clear, 1f to scene.base)
                onDrawWithContent {
                    drawContent()
                    if (replay == null) drawRect(edges)
                }
            }, playback::seconds)
            if (!playback.reduced && (replay == null || !playback.finished)) {
                val (symbol, action) = when {
                    playback.finished -> LucideIcons.RefreshCw to WelcomeText.replayAnimation
                    playback.paused -> LucideIcons.PlayFilled to WelcomeText.resumeAnimation
                    else -> LucideIcons.PauseFilled to WelcomeText.pauseAnimation
                }
                IconSymbolButton(symbol, action, playback::toggle,
                    Modifier.align(Alignment.TopEnd).size(Spacing.touchTarget), tint = scene.ink)
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TatmainName(scene.ink)
            if (quran != null) SignatureVerse(scene, quran)
            SignatureReflection(scene)
            Spacer(Modifier.height(Spacing.xl))
        }
    }) { children, constraints ->
        // Measure the words first. Only the artwork shrinks on a short phone, then the panel scrolls.
        val loose = constraints.copy(minHeight = 0, minWidth = 0)
        val words = children[1].measure(loose)
        val room = (constraints.minHeight - words.height).coerceAtLeast(0)
        val ideal = if (replay == null) (room * SIGNATURE_ASPECT).toInt() else loose.maxWidth
        val width = ideal.coerceIn(240.dp.roundToPx(), 440.dp.roundToPx()).coerceAtMost(loose.maxWidth)
        val picture = children[0].measure(loose.copy(maxWidth = width))
        val contentHeight = picture.height + words.height
        val height = maxOf(constraints.minHeight, contentHeight)
        layout(constraints.maxWidth, height) {
            val top = (height - contentHeight) / 2
            picture.place((constraints.maxWidth - picture.width) / 2, top)
            words.place(0, top + picture.height)
        }
    }
}

@Composable
private fun SignatureVerse(scene: WelcomeScene, quran: Quran) {
    val type = QuranTheme.typography
    val ref = BrandName.AYAH
    val margin = Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide)
    Spacer(Modifier.height(Spacing.s))
    Canvas(Modifier.width(90.dp).height(7.dp)) {
        val ink = scene.accent
        val gap = Offset(8.dp.toPx(), 0f)
        drawLine(ink.copy(alpha = .52f), Offset(0f, center.y), center - gap, .7.dp.toPx())
        drawLine(ink.copy(alpha = .52f), center + gap, Offset(size.width, center.y), .7.dp.toPx())
        rotate(45f) { drawRect(ink, center - Offset(2.dp.toPx(), 2.dp.toPx()), Size(4.dp.toPx(), 4.dp.toPx())) }
    }
    Spacer(Modifier.height(Spacing.l))
    QuranText(quran.arabic.ayah(ref), type.arabicMadani, margin, scene.ink, textAlign = TextAlign.Center)
    Spacer(Modifier.height(Spacing.s))
    val source = "${quran.metadata.surah(ref.surah).transliteratedName}   ·   ${ref.surah}:${ref.ayah}"
    QuranText(source, type.compactEntry, margin, scene.accent, textAlign = TextAlign.Center)
}

// Our own words stay separate from the imported ayah and the reader’s translation settings.
@Composable
private fun ColumnScope.SignatureReflection(scene: WelcomeScene) {
    val type = QuranTheme.typography
    Spacer(Modifier.height(Spacing.xl))
    QuranText(WelcomeText.reflection, type.label, Modifier.semantics { heading() }, scene.secondary)
    Spacer(Modifier.height(Spacing.s))
    TatmainReflection(scene.ink)
}
