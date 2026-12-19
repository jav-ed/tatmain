package com.example.quran.core.design.components.controls.seek.selector

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.resources.Res
import com.example.quran.resources.overview_dusk
import org.jetbrains.compose.resources.painterResource

private val pine = Color(0xFF143D34)
private val bronze = Color(0xFF906023)
private val night = Color(0xFF061C25)

/** Keep the mosque opposite the ribbon. Only the artwork mirrors, so the scale still follows the finger. */
@Composable
internal fun BoxScope.BookmarkDusk(armed: Boolean) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.matchParentSize().background(night).graphicsLayer { scaleX = if (rtl) 1f else -1f }) {
        Image(
            painterResource(Res.drawable.overview_dusk), contentDescription = null,
            modifier = Modifier.matchParentSize().graphicsLayer {
                // Bring the skyline up above the ruler while keeping the minarets at the edge.
                transformOrigin = TransformOrigin(1f, 1f)
                scaleX = 1.18f
                scaleY = 1.18f
            },
            alignment = BiasAbsoluteAlignment(1f, .65f), contentScale = ContentScale.Crop,
        )
        Box(Modifier.matchParentSize()
            .background(Brush.horizontalGradient(0f to night, .58f to night.copy(alpha = .46f), 1f to Color.Transparent))
            .background(Brush.verticalGradient(0f to night.copy(alpha = .15f), .38f to Color.Transparent,
                .64f to night.copy(alpha = .75f), .87f to night))
            .border(1.dp, gold.copy(alpha = .32f), ControlStyle.featureCard))
    }
    Ribbon(armed)
}

@Composable
private fun BoxScope.Ribbon(armed: Boolean) {
    // Stay inside the dial’s reserved margin on narrow phones. The wider drag target is unchanged.
    val slot = Modifier.align(Alignment.TopEnd).fillMaxWidth(.21f).wrapContentWidth(Alignment.End)
    Box(slot.padding(end = 14.dp).size(48.dp, 72.dp).drawBehind {
        val ribbon = Path().apply {
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(center.x, size.height * .8f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(ribbon, if (armed) gold else pine)
        for (x in listOf(4.dp.toPx(), size.width - 4.dp.toPx())) {
            drawLine((if (armed) bronze else gold).copy(alpha = .45f), Offset(x, 0f), Offset(x, size.height * .95f), 1.dp.toPx())
        }
    }, contentAlignment = Alignment.TopCenter) {
        LucideIcon(LucideIcons.X, if (armed) pine else gold,
            Modifier.padding(top = 18.dp).then(if (armed) Modifier.testTag(CANCEL_TAG) else Modifier), size = 23.dp)
    }
}
