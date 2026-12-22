package com.example.quran.core.design.marks.drawings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.Wake
import kotlin.math.sqrt

private val MIDDLE = at(50f, 50f)

// The six-petal rosette that Islamic geometry grows from: six petals from the middle, six more that join their tips, inside a ring that holds them.
internal fun rosette(): Mark {
    val reach = 36f
    fun tip(step: Int) = MIDDLE + toward(60f * step - 90f) * reach
    val petals = (0 until 6).flatMap { cutLeaf(MIDDLE, (MIDDLE + tip(it)) / 2f, tip(it), 13f, 0.5f) }
    val between = (0 until 6).flatMap { cutLeaf(tip(it), (tip(it) + tip(it + 1)) / 2f, tip(it + 1), 9f, 0.5f) }
    return Mark(listOf(MarkPart(circle(MIDDLE, 41f), HALF_LIT, stroke = 2.4f)) + petals + between)
}

// Seven cells of a honeycomb, each cut like a stone: a face and six edges round it, lit from above on the left. The one in the middle is the brightest and swells once when the emblem wakes.
internal fun honeycomb(): Mark {
    val spacing = sqrt(3f) * 15.2f
    val around = (0 until 6).flatMap { cell(MIDDLE + toward(60f * it) * spacing, middle = false) }
    return Mark(around + cell(MIDDLE, middle = true))
}

private fun cell(center: Offset, middle: Boolean): List<MarkPart> {
    fun corners(radius: Float) = List(6) { center + toward(60f * it - 90f) * radius }
    val outer = corners(14f)
    val inner = corners(8.6f)
    // The edges from the top corner on, clockwise: the upper left one is lit, the two beside it are half lit and those away from the light are shaded.
    fun edges(vararg which: Int) = Path().apply { which.forEach { addPath(outline(listOf(outer[it], outer[(it + 1) % 6], inner[(it + 1) % 6], inner[it]))) } }
    val wake = if (middle) Wake.Pulse else Wake.None
    return listOf(
        MarkPart(edges(1, 2, 3), SHADED, wake = wake, pivot = center),
        MarkPart(edges(0, 4), if (middle) LIT else HALF_LIT, wake = wake, pivot = center, joined = true),
        MarkPart(edges(5), LIT, wake = wake, pivot = center, joined = true),
        MarkPart(outline(inner), if (middle) LIT else HALF_LIT, wake = wake, pivot = center, joined = true),
    )
}
