package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.scene.pictures.rotatedAbout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A palm in a coordinate system of its own: a unit is a 180th of the width of the picture, the foot stands at y 0 and the palm grows toward negative y, so the picture sets it on the bank and
 * can turn it over for its reflection. The [trunk] and the [fronds] are kept apart so a breeze can lean the whole palm about its foot and flutter each frond about the top of the trunk.
 */
internal class Palm(val foot: Offset, val top: Offset, val trunk: Path, val fronds: List<Path>)

/** The palms of the oasis, made once, when the first oasis is drawn. */
internal val OASIS_PALM_LIST: List<Palm> by lazy {
    listOf(palm(x = 11f, height = 67f, lean = 13f, scale = 1f), palm(x = 49f, height = 39f, lean = -3f, scale = 0.8f), palm(x = 169f, height = 55f, lean = -11f, scale = 0.9f))
}

/** The palms of the oasis as one silhouette: one path, so a shape drawn with some transparency (the reflection) shows no darker place where two fronds cross. */
internal val OASIS_PALMS: Path by lazy { silhouette(OASIS_PALM_LIST) { _, _, path -> path } }

/**
 * The palms in the wind: every palm leans about its foot by [lean] degrees, and each of its fronds flutters about the top of the trunk by its own small angle that follows [seconds]. The
 * result is one path again, built for this moment.
 */
internal fun swayedPalms(lean: Float, seconds: Float): Path = silhouette(OASIS_PALM_LIST) { palmIndex, frondIndex, path ->
    val palm = OASIS_PALM_LIST[palmIndex]
    if (frondIndex < 0) path.rotatedAbout(palm.foot, lean * (1f + 0.15f * palmIndex))
    else path.rotatedAbout(palm.top, FLUTTER_DEGREES * sin(seconds * 1.7f + palmIndex * 2.1f + frondIndex * 0.9f)).rotatedAbout(palm.foot, lean * (1f + 0.15f * palmIndex))
}

// The least the fronds flutter, in degrees.
private const val FLUTTER_DEGREES = 2.2f

// All the shapes of the silhouette in one path; [shaped] gets the palm, the frond (-1 for the trunk) and the shape, and gives the shape to add.
private fun silhouette(palms: List<Palm>, shaped: (palmIndex: Int, frondIndex: Int, shape: Path) -> Path): Path = Path().apply {
    palms.forEachIndexed { palmIndex, palm ->
        addPath(shaped(palmIndex, -1, palm.trunk))
        palm.fronds.forEachIndexed { frondIndex, frond -> addPath(shaped(palmIndex, frondIndex, frond)) }
    }
}

// The fronds spread from the top of the trunk at these angles (degrees, 0 to the right, 90 straight up); every other one is shorter, so the crown is not a star.
private val FROND_ANGLES = listOf(-22f, -4f, 17f, 29f, 42f, 60f, 84f, 105f, 127f, 144f, 159f, 172f, 191f, 203f)
private const val LONG_FROND = 29f
private const val SHORT_FROND = 22f

// A palm: a trunk from its foot at [x] that bends a little and ends [height] up and [lean] to the side, with the fronds on its top. [scale] sizes the width of the trunk and the fronds.
// Every shape of the silhouette is drawn in the same direction (counterclockwise on the screen) because they all lie in one path: shapes drawn in opposite directions would cancel where they
// cross, and the trunk of one palm would show a hole where the frond of the next lies over it.
private fun palm(x: Float, height: Float, lean: Float, scale: Float): Palm {
    val topX = x + lean
    val topY = -height
    val bendX = x + lean * 0.15f
    val trunk = Path().apply {
        moveTo(x + 2.4f * scale, 0f)
        quadraticTo(bendX + 2.4f * scale, -height * 0.55f, topX + 1.2f * scale, topY)
        lineTo(topX - 1.2f * scale, topY)
        quadraticTo(bendX, -height * 0.55f, x - 2.4f * scale, 0f)
        close()
    }
    val fronds = FROND_ANGLES.mapIndexed { index, degrees -> frond(topX, topY, degrees, (if (index % 2 == 1) SHORT_FROND else LONG_FROND) * scale, scale) }
    return Palm(Offset(x, 0f), Offset(topX, topY), trunk, fronds)
}

// A curved rib with tapered, hanging leaflets. All contours wind the same way as the trunk.
private fun frond(topX: Float, topY: Float, degrees: Float, length: Float, scale: Float): Path {
    val angle = degrees * PI.toFloat() / 180f
    val dx = cos(angle) * length
    val dy = -sin(angle) * length
    val droop = (7f + 14f * kotlin.math.abs(cos(angle))) * scale
    fun at(t: Float) = Offset(topX + dx * t, topY + dy * t + droop * t * t)
    val tip = at(1f)
    val normal = Offset(-sin(angle), -cos(angle)) * scale
    return Path().apply {
        moveTo(topX, topY)
        quadraticTo(topX + dx * .5f - normal.x, topY + dy * .5f - normal.y, tip.x, tip.y)
        quadraticTo(topX + dx * .5f + normal.x, topY + dy * .5f + normal.y, topX, topY)
        close()
        for (i in 1..16) {
            val t = i / 18f
            val base = at(t)
            val extent = scale * (1f - t * t) * (4.6f + 3.7f * sin(t * PI.toFloat()))
            val sweep = Offset(cos(angle) * .54f, 1f - .42f * sin(angle)) * extent
            val end = at(t + .11f) + sweep
            val mid = (base + end) * .5f + Offset(0f, -scale * .95f)
            val across = Offset(end.y - base.y, base.x - end.x) * .085f
            moveTo(base.x, base.y)
            quadraticTo(mid.x - across.x, mid.y - across.y, end.x, end.y)
            quadraticTo(mid.x + across.x, mid.y + across.y, base.x, base.y)
            close()
        }
    }
}
