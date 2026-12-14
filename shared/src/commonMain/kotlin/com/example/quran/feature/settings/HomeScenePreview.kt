package com.example.quran.feature.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.motion.panWithinFrame
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.PicturePreview
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.ScenePicture
import kotlin.math.roundToInt

/** A short camera drift over the chosen drawing. A new minute repaints it without replaying the entrance. */
@Composable
internal fun HomeScenePreview(scene: Scene, sky: SkyNow, modifier: Modifier = Modifier) {
    val reduced = LocalSystemReducesMotion.current
    // Navigation restores saveable state after a trip to Home settings. Compare the saved selection itself on return.
    val seen = rememberSaveable { mutableStateOf<String?>(null) }
    val selection = remember(scene) { listOf(scene.picture.name, scene.light.name, scene.place.name, scene.movement.name).joinToString() }
    val drift = remember(scene) { Animatable(if (seen.value == selection || reduced) 0f else 1f) }
    val settle = motionSpec<Float>(Motion.SLOW_MILLIS)
    LaunchedEffect(scene, reduced) {
        seen.value = selection
        if (reduced) drift.snapTo(0f) else if (drift.value > 0f) drift.animateTo(0f, settle)
    }

    val picture = scene.picture
    Box(modifier.clip(ControlStyle.standard).clearAndSetSemantics {}) {
        PicturePreview(
            scene, sky,
            Modifier.graphicsLayer {
                // Move the recorded layer alone. The extra scale keeps both edges covered.
                val margin = if (reduced) 0f else .045f * drift.value
                panWithinFrame(horizontal = -margin * .85f, margin = margin)
            }.layout { measurable, bounds ->
                val w = bounds.maxWidth
                val h = bounds.maxHeight
                // Keep the landscape tall enough to see the tops of the trees and the water below.
                val height = if (picture.usesTheme) h else maxOf(h, (w * 1.48f).roundToInt())
                val focus = when {
                    picture.hasSky -> picture.skyScene().horizon - .075f
                    picture == ScenePicture.Sundial -> .63f
                    picture == ScenePicture.Moon -> .49f
                    else -> .55f
                }
                val top = (h * .5f - height * focus).roundToInt().coerceIn(h - height, 0)
                val image = measurable.measure(Constraints.fixed(w, height))
                layout(w, h) { image.place(0, top) }
            },
            corner = 0.dp,
            veiled = false,
        )
    }
}

// Keep the words on opaque paper. Only the landscape fades, including when a long title makes the row taller.
@Composable
internal fun HomeSceneRow(title: String, summary: String, onOpen: () -> Unit, preview: @Composable (Modifier) -> Unit) {
    val paper = QuranTheme.colors.surface
    val large = isLargeText()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val textShare = if (large) .64f else .50f
    Box(
        Modifier.fillMaxWidth().heightIn(min = 112.dp).clip(ControlStyle.standard)
            .background(paper).clickable(role = Role.Button, onClick = onOpen),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            // The illustration overlaps the text area for the width of the wash.
            val overlap = .16f
            val pictureShare = 1f - textShare + overlap
            preview(
                Modifier.fillMaxWidth(pictureShare).fillMaxHeight().drawWithCache {
                    val edge = size.width * overlap / pictureShare
                    val fade = Brush.horizontalGradient(
                        listOf(paper, paper.copy(alpha = 0f)),
                        startX = if (rtl) size.width - edge else edge,
                        endX = if (rtl) 0f else size.width,
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(fade)
                    }
                },
            )
        }
        Column(
            Modifier.fillMaxWidth(textShare).padding(start = Spacing.l, top = Spacing.l, bottom = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                QuranText(title, QuranTheme.typography.entry, Modifier.weight(1f, fill = false))
                RowChevron()
            }
            QuranText(summary, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
    }
}
