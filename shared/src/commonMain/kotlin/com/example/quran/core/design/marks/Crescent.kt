package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A crescent moon, a circle with a second circle cut out of it. [openingDegrees] is the way the horns face in screen angles (0 is right, -90 is up), so a
 * finial on a dome can lean a little to the side like the ones on real minarets. It is a path, so the caller draws it filled in any colour.
 */
fun crescent(center: Offset, radius: Float, openingDegrees: Float = FINIAL_OPENING): Path {
    require(radius > 0f) { "A crescent needs a radius above zero, got $radius" }
    val radians = openingDegrees * PI.toFloat() / 180f
    val bite = Offset(cos(radians), sin(radians)) * (radius * BITE_SHIFT)
    val moon = Path().apply { addOval(Rect(center, radius)) }
    val cut = Path().apply { addOval(Rect(center + bite, radius * BITE_RADIUS)) }
    return Path.combine(PathOperation.Difference, moon, cut)
}

/** Up and a little to the right, the way a crescent often leans on top of a dome. */
const val FINIAL_OPENING = -50f

// The cut is a smaller circle, moved toward the opening: that gives horns that taper to a point and a body about half as thick as the moon is wide.
private const val BITE_RADIUS = 0.8f
private const val BITE_SHIFT = 0.38f
