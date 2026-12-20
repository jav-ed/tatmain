package com.example.quran.core.design.components.controls.seek.selector

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.resources.Res
import com.example.quran.resources.overview_dusk
import com.example.quran.resources.selector_coast
import com.example.quran.resources.selector_dunes
import org.jetbrains.compose.resources.painterResource

private val night = Color(0xFF061C25)

/** Use the same offline artwork for the player, the demonstration and the small choices. */
@Composable
internal fun SelectorArtwork(background: SelectorBackground, modifier: Modifier, swatch: Boolean = false) {
    val picture = when (background) {
        SelectorBackground.Glass -> {
            val tint = if (swatch) Color(0xFF53726F) else sea.copy(alpha = .86f)
            Box(modifier.background(Brush.verticalGradient(listOf(tint, sea))))
            return
        }
        SelectorBackground.Olive -> {
            Box(modifier.olivePaper(swatch))
            return
        }
        SelectorBackground.Mosque -> Res.drawable.overview_dusk
        SelectorBackground.Dunes -> Res.drawable.selector_dunes
        SelectorBackground.Coast -> Res.drawable.selector_coast
    }

    // Keep the minarets opposite the ribbon, in either layout direction.
    val mosque = background == SelectorBackground.Mosque
    val mirror = mosque && LocalLayoutDirection.current == LayoutDirection.Ltr
    Box(modifier.background(night).graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
        Image(
            painterResource(picture), contentDescription = null,
            modifier = Modifier.matchParentSize().graphicsLayer {
                if (mosque && !swatch) {
                    transformOrigin = TransformOrigin(1f, 1f)
                    scaleX = 1.18f
                    scaleY = 1.18f
                }
            },
            alignment = BiasAbsoluteAlignment(if (mosque) 1f else 0f, .65f), contentScale = ContentScale.Crop,
        )
        if (swatch) return@Box
        val shade = if (mosque) {
            Brush.horizontalGradient(0f to night, .58f to night.copy(alpha = .46f), 1f to Color.Transparent)
        } else {
            Brush.horizontalGradient(listOf(.24f, .62f, .24f).map { night.copy(alpha = it) })
        }
        Box(Modifier.matchParentSize().background(shade)
            .background(Brush.verticalGradient(0f to night.copy(alpha = if (mosque) .15f else .38f),
                .38f to Color.Transparent, .64f to night.copy(alpha = .75f), .87f to night))
            .border(1.dp, gold.copy(alpha = .32f), ControlStyle.featureCard))
    }
}
