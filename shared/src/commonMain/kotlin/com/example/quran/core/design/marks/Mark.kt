package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import com.example.quran.core.design.marks.drawings.datePalm
import com.example.quran.core.design.marks.drawings.earOfGrain
import com.example.quran.core.design.marks.drawings.honeycomb
import com.example.quran.core.design.marks.drawings.kaaba
import com.example.quran.core.design.marks.drawings.moon
import com.example.quran.core.design.marks.drawings.oliveBranch
import com.example.quran.core.design.marks.drawings.quranOnItsStand
import com.example.quran.core.design.marks.drawings.rosette

/**
 * How strongly a part of a mark is drawn, as the share of the ornament colour that is mixed into the page colour. Marks are drawn in opaque colours
 * and never with transparency, because their parts touch and overlap and a transparent overlap would show as a darker seam.
 */
enum class MarkTone(val share: Float) { Faint(0.28f), Shade(0.45f), Body(0.62f), Light(0.78f), Strong(1f) }

/**
 * One shape of a mark, in a frame [MARK_FRAME] units wide and high. [stroke] is the width of the line in the same units, or null when the shape is filled. The path is never changed after it is made,
 * so a mark can be kept and drawn again. [length] and [bounds] are only for a mark that draws itself on (see `drawMark`) and are measured the first time they are asked for.
 * [wake] is how the part moves when its emblem wakes (see [Wake]); it turns and stretches about [pivot] when one is given, otherwise about its foot (the middle of the lower edge of its box) for what stands
 * on something and about its middle for what spreads, swells or breathes.
 * A [joined] part is one piece with the part before it (the shaded side of a leaf with its lit side): the two are drawn on together and wake together.
 */
class MarkPart(
    val path: Path,
    val tone: MarkTone,
    val stroke: Float? = null,
    val wake: Wake = Wake.None,
    val pivot: Offset? = null,
    val joined: Boolean = false,
) {
    /** How long the line of a stroked part is, in frame units: the distance the pen goes along when the part is drawn on. A stroked part is one contour (a line, a curve, a circle), so this is the length of the whole line. */
    val length: Float by lazy { PathMeasure().apply { setPath(path, false) }.length }

    /** The box around the shape: a filled part grows from its pivot, or from the middle of its lower edge, when it is drawn on. */
    val bounds: Rect by lazy { path.getBounds() }
}

class Mark(val parts: List<MarkPart>) {
    /** How many pieces the mark is drawn on in, one after another: its parts, with the joined ones counted with the part they belong to. */
    val pieces: Int = parts.count { !it.joined }
}

/** The width and the height of the frame every mark is drawn in. The caller scales it to the size it needs. */
const val MARK_FRAME = 100f

/**
 * The marks that stand for a reciter, who is a person, so none of them is a building or a face: the Quran on its stand, the Kaaba, the moon, two
 * pieces of Islamic geometry and three plants. One is chosen for each reciter by the place the reciter has in the list, see `markKindOf`.
 */
enum class MarkKind { QuranOnItsStand, Kaaba, Moon, Rosette, Honeycomb, OliveBranch, DatePalm, EarOfGrain }

fun markOf(kind: MarkKind): Mark = when (kind) {
    MarkKind.QuranOnItsStand -> quranOnItsStand()
    MarkKind.Kaaba -> kaaba()
    MarkKind.Moon -> moon()
    MarkKind.Rosette -> rosette()
    MarkKind.Honeycomb -> honeycomb()
    MarkKind.OliveBranch -> oliveBranch()
    MarkKind.DatePalm -> datePalm()
    MarkKind.EarOfGrain -> earOfGrain()
}
