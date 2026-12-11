package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private fun degrees(value: Float) = value * PI.toFloat() / 180f

// The six-petal rosette that Islamic geometry grows from: a circle and six more of the same size, each centred on the first, inside a ring that holds them.
internal fun rosette(): Mark {
    val middle = Offset(50f, 50f)
    val radius = 17f
    val circles = (0 until 6).map { step ->
        val angle = degrees(60f * step)
        MarkPart(circle(middle + Offset(cos(angle), sin(angle)) * radius, radius), MarkTone.Body, stroke = 2.2f)
    }
    return Mark(listOf(MarkPart(circle(middle, radius), MarkTone.Body, stroke = 2.2f)) + circles + MarkPart(circle(middle, 2 * radius), MarkTone.Strong, stroke = 3f))
}

// Seven hexagons of a honeycomb, the one in the middle in the full colour. They are smaller than their cells, so thin gaps show between them.
internal fun honeycomb(): Mark {
    val middle = Offset(50f, 50f)
    val cell = 15f
    val hexagon = 13.5f
    val spacing = sqrt(3f) * cell
    fun hexagonAt(center: Offset) = polygon(*Array(6) { corner ->
        val angle = degrees(30f + 60f * corner)
        (center.x + cos(angle) * hexagon) to (center.y + sin(angle) * hexagon)
    })
    val around = (0 until 6).map { step ->
        val angle = degrees(60f * step)
        MarkPart(hexagonAt(middle + Offset(cos(angle), sin(angle)) * spacing), MarkTone.Body)
    }
    // The cell in the middle swells once when the emblem wakes.
    return Mark(around + MarkPart(hexagonAt(middle), MarkTone.Strong, wake = Wake.Pulse))
}
