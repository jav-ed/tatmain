package com.example.quran.core.design.marks.tatmain

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.quran.core.model.words.BrandName

// The website's lettering of the name (Tatmain_Web src/Assets/Art/Tatmain.svg), letter by letter with the x where the SVG places it.
// wordmark_match.py (Code/Development/Brand) fails when the two stop matching, so change the lettering on the website and copy it here.
private const val VIEW_TOP = -8f
private const val VIEW_WIDTH = 468f
private const val VIEW_HEIGHT = 108f

private const val LETTER_T = "M0 32C2 12 7 8 18 8C32 8 46 12 64 11Q75 11 82 7L84 9Q80 19 64 19L45 18V70C45 82 47 86 55 88V91H20V88C29 86 30 82 30 70V16Q22 15 16 15C8 15 6 22 3 32Z"
private const val LETTER_A = "M45 37 56 31H58V77Q58 87 65 84L66 87Q62 93 55 93C48 93 45 89 44 82C39 89 32 93 23 93C9 93 0 82 0 65C0 45 13 32 31 32Q39 32 45 37ZM44 47C42 41 37 37 30 37C20 37 14 46 14 62C14 77 19 86 29 86Q39 86 44 75Z"
private const val LETTER_T_SMALL = "M0 35C12 32 18 26 21 14H24V33H43L39 39H24V71C24 84 31 90 43 81L45 84Q39 93 28 93Q10 93 10 73V39H0Z"
private const val LETTER_M = "M0 38 18 31H21V43C27 36 34 32 43 32C52 32 58 36 60 44C67 36 74 32 83 32C96 32 102 40 102 54V78Q102 87 109 88V91H81V88Q88 87 88 78V56C88 44 84 40 77 40Q69 40 62 49V78Q62 87 69 88V91H41V88Q48 87 48 78V56C48 44 44 40 37 40Q28 40 21 49V78Q21 87 28 88V91H0V88Q7 87 7 78V51C7 43 6 41 0 41Z"
private const val LETTER_I_STEM = "M0 38 18 31H21V78Q21 87 28 88V91H0V88Q7 87 7 78V51C7 43 6 41 0 41Z"
private const val LETTER_N = "M0 38 18 31H21V43Q30 32 43 32C56 32 62 40 62 54V74C62 85 66 87 73 86L74 89C66 96 48 95 48 78V56C48 44 44 40 37 40Q28 40 21 49V78Q21 87 28 88V91H0V88Q7 87 7 78V51C7 43 6 41 0 41Z"

private val LETTERS = listOf(
    LETTER_T to 0f, LETTER_A to 61f, LETTER_T_SMALL to 125f, LETTER_M to 174f, LETTER_A to 289f, LETTER_I_STEM to 360f, LETTER_N to 394f,
)

// The dot of the i is the Morning Dew drop at half size, as the SVG places it.
private const val DROP_SCALE = 0.5f
private val DROP_AT = Offset(358f, -7f)

/** The ratio of width to height, for a caller that sizes the wordmark by its height. */
internal const val WORDMARK_ASPECT = VIEW_WIDTH / VIEW_HEIGHT

// Parsed once for the whole app: the letters never change, and the loader, the welcome and the share card all draw them.
private val WORDMARK: Path = Path().apply {
    fillType = PathFillType.EvenOdd
    LETTERS.forEach { (data, x) -> addPath(PathParser().parsePathString(data).toPath(), Offset(x, 0f)) }
    val drop = PathParser().parsePathString(MORNING_DEW).toPath()
    drop.transform(Matrix().apply { scale(DROP_SCALE, DROP_SCALE) })
    addPath(drop, DROP_AT)
}

/**
 * The name Tatmain in the lettering of the website, filled with [ink] and [width] wide. A screen reader hears the name, as a heading
 * when [heading] says the wordmark stands as the title of its page.
 */
@Composable
internal fun TatmainWordmark(ink: Color, width: Dp, modifier: Modifier = Modifier, heading: Boolean = false) {
    Canvas(modifier.size(width, width / WORDMARK_ASPECT).semantics {
        contentDescription = BrandName.LATIN
        if (heading) heading()
    }) {
        val k = size.width / VIEW_WIDTH
        scale(k, k, pivot = Offset.Zero) {
            translate(0f, -VIEW_TOP) { drawPath(WORDMARK, ink) }
        }
    }
}
