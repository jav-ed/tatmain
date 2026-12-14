package com.example.quran.feature.reader.share

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

// Keep the original preview width, including on a tablet.
private const val PREVIEW_MAX_WIDTH_DP = 300

/** Measure the complete card at export density; never place or draw one that exceeds the bitmap budget. */
@Composable
internal fun CardPreview(
    content: CardContent,
    look: CardLook,
    layer: GraphicsLayer,
    onMeasured: (Int) -> Unit,
    onRecorded: () -> Unit,
) {
    require(content.ayahs.size <= MAX_CARD_AYAHS) { "Image preview received ${content.ayahs.size} ayat; the composition limit is $MAX_CARD_AYAHS" }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val target = minOf(constraints.maxWidth, with(LocalDensity.current) { PREVIEW_MAX_WIDTH_DP.dp.roundToPx() })
        val scale = target / (CARD_WIDTH_DP * CARD_DENSITY)
        Box(
            Modifier
                .border(HAIRLINE, QuranTheme.colors.divider)
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    val fits = placeable.height <= MAX_CARD_HEIGHT_PX
                    // Zero height for a refused card: no invisible tall bitmap or clipped preview is ever produced.
                    layout((placeable.width * scale).roundToInt(), if (fits) (placeable.height * scale).roundToInt() else 0) {
                        if (fits) placeable.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                },
        ) {
            ShareCard(content, look, layer, Modifier.onSizeChanged { onMeasured(it.height) }, onRecorded)
        }
    }
}
