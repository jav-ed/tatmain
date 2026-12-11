package com.example.quran.core.design.scene.window

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.scene.choice.PHONE_RATIO
import com.example.quran.core.design.scene.choice.PicturePreview
import com.example.quran.core.design.scene.pictures.skyScene
import kotlin.math.roundToInt

/**
 * A framed window onto the horizon of a scene at this hour, for a page that has room and no words to keep clear of (the player's page of a recording played whole, owner 2026-12-05). The
 * horizon stands a little above the middle, so the sky and the land both have room; the picture is drawn at the shape of a phone, as on the home, so its land stands to the sky as it does
 * there. It is a picture only, so a screen reader passes over it.
 */
@Composable
fun SceneWindow(view: SceneView, modifier: Modifier = Modifier) {
    val horizon = view.scene.picture.skyScene().horizon
    Box(modifier.fillMaxWidth().aspectRatio(WINDOW_RATIO).clip(RoundedCornerShape(CORNER)).clearAndSetSemantics {}) {
        PicturePreview(
            view.scene, view.sky,
            Modifier.layout { measurable, constraints ->
                val width = (constraints.maxWidth * ZOOM).roundToInt()
                val height = (width / PHONE_RATIO).roundToInt()
                val picture = measurable.measure(Constraints.fixed(width, height))
                val x = (constraints.maxWidth - width) / 2
                val y = (constraints.maxHeight * HORIZON_AT - height * horizon).roundToInt().coerceIn(constraints.maxHeight - height, 0)
                layout(constraints.maxWidth, constraints.maxHeight) { picture.place(x, y) }
            },
            corner = 0.dp,
            veiled = false,
        )
    }
}

// A window a half wider than tall, its horizon at this share of its height from the top, the picture this many times as wide as the window so its land fills it at the sides.
private const val WINDOW_RATIO = 1.5f
private const val HORIZON_AT = 0.45f
private const val ZOOM = 1.08f
private val CORNER = 18.dp
