package com.example.quran.widget.appearance

import com.example.quran.core.scene.ScenePicture
import com.example.quran.widget.WidgetKind

internal enum class Treatment(val title: String) {
    Paper("Paper"), Arch("Arch"), Picture("Landscape"), Home("Follow Home")
}

internal enum class TimetableLayout(val title: String) {
    Adaptive("Auto"), Grid("Rows"), List("List"), Focus("Next only")
}

/** A launcher owns the size. It is intentionally absent from a saved design. */
internal data class Appearance(
    val treatment: Treatment = Treatment.Paper,
    val picture: ScenePicture = ScenePicture.AqsaSunset,
    val layout: TimetableLayout = TimetableLayout.Adaptive,
    val countdown: Boolean = true,
    val date: Boolean = true,
    val place: Boolean = true,
    val arabic: Boolean = true,
    val serif: Boolean = true,
    val progress: Boolean = true,
) {
    val title get() = if (treatment == Treatment.Picture) picture.label else treatment.title

    fun scene(home: ScenePicture): ScenePicture? = when (treatment) {
        Treatment.Paper, Treatment.Arch -> null
        Treatment.Picture -> picture
        Treatment.Home -> home
    }

    fun encode() = listOf("1", treatment.name, picture.name, layout.name, countdown, date, place, arabic, serif, progress).joinToString("|")

    companion object {
        fun initial(kind: WidgetKind) = if (kind == WidgetKind.Next) Appearance(Treatment.Arch) else Appearance()

        fun decode(encoded: String): Appearance {
            val p = encoded.split('|')
            require(p.size == 10 && p[0] == "1") { "Unsupported widget appearance version or field count: $encoded" }
            return Appearance(Treatment.valueOf(p[1]), ScenePicture.valueOf(p[2]), TimetableLayout.valueOf(p[3]),
                p[4].toBooleanStrict(), p[5].toBooleanStrict(), p[6].toBooleanStrict(), p[7].toBooleanStrict(),
                p[8].toBooleanStrict(), p[9].toBooleanStrict())
        }
    }
}
