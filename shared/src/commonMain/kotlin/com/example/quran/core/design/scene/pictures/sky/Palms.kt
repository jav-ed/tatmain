package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.scene.pictures.rotatedAbout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A palm in a coordinate system of its own: a unit is a 180th of the width of the picture, the foot stands at y 0 and the palm grows toward negative y, so the picture sets it on the bank and
 * can turn it over for its reflection. The [trunk] and the [fronds] are kept apart so a breeze can lean the whole palm about its foot and flutter each frond about the top of the trunk.
 */
internal class Palm(val foot: Offset, val top: Offset, val trunk: Path, val fronds: List<Path>)

/** The palms of the oasis, made once, when the first oasis is drawn. */
internal val OASIS_PALM_LIST: List<Palm> by lazy {
    listOf(palm(x = 26f, height = 62f, lean = 8f, scale = 1f), palm(x = 46f, height = 46f, lean = -5f, scale = 0.8f), palm(x = 158f, height = 52f, lean = -8f, scale = 0.9f))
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
private val FROND_ANGLES = listOf(-18f, 14f, 42f, 68f, 92f, 116f, 142f, 168f, 198f)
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

// A frond is a leaf shape from the top of the trunk to a tip [length] away at [degrees]; the tip sags toward the ground the more the frond lies to the side.
private fun frond(topX: Float, topY: Float, degrees: Float, length: Float, scale: Float): Path {
    val angle = degrees * PI.toFloat() / 180f
    val tipX = topX + cos(angle) * length
    val tipY = topY - sin(angle) * length + cos(angle) * cos(angle) * 8f * scale
    val middleX = (topX + tipX) / 2f
    val middleY = (topY + tipY) / 2f - 4f * scale
    // The two edges of the leaf bow out to either side of the line from the top to the tip.
    val sideX = -(tipY - topY)
    val sideY = tipX - topX
    val sideLength = hypot(sideX, sideY)
    val bow = 4f * scale
    return Path().apply {
        moveTo(topX, topY)
        quadraticTo(middleX + sideX / sideLength * bow, middleY + sideY / sideLength * bow, tipX, tipY)
        quadraticTo(middleX - sideX / sideLength * bow, middleY - sideY / sideLength * bow, topX, topY)
        close()
        // The small leaflets share their frond's hinge and reflection.
        for (i in 2..8) {
            val t = i * .1f
            val x = topX + (tipX - topX) * t
            val y = topY + (tipY - topY) * t - 8f * scale * t * (1f - t)
            val reach = (1f - t) * scale
            moveTo(x, y)
            quadraticTo(x + (tipX - x) * .24f, y + reach * 2f, x + (tipX - x) * .34f, y + reach * 6f)
            lineTo(x + (tipX - x) * .08f, y + reach)
            close()
        }
    }
}
