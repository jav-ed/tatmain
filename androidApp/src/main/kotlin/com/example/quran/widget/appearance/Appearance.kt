package com.example.quran.widget.appearance

import com.example.quran.core.scene.ScenePicture
import com.example.quran.widget.WidgetKind

internal enum class Treatment(val title: String) {
    Paper("Paper"), Arch("Arch"), Picture("Landscape"), Home("Follow Home"),
    Halo("Halo"), Madinah("Madinah"), Folio("Folio")
}

internal enum class PaperStyle(val title: String) {
    Olive("Olive"), Bookplate("Bookplate"), Meridian("Meridian"), Plain("Plain")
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
    // The reader knows where they are. Copies placed before 2026-12-22 have it saved as on and keep it.
    val place: Boolean = false,
    val arabic: Boolean = true,
    val serif: Boolean = true,
    val progress: Boolean = true,
    val paper: PaperStyle = PaperStyle.Olive,
) {
    val title get() = when (treatment) {
        Treatment.Picture -> picture.label
        Treatment.Paper -> paper.title
        else -> treatment.title
    }

    val printedPaper get() = treatment == Treatment.Paper && paper != PaperStyle.Plain

    fun scene(home: ScenePicture): ScenePicture? = when (treatment) {
        Treatment.Paper, Treatment.Arch, Treatment.Halo, Treatment.Folio -> null
        Treatment.Madinah -> ScenePicture.Madinah
        Treatment.Picture -> picture
        Treatment.Home -> home
    }

    fun encode() = listOf("2", treatment.name, picture.name, layout.name, countdown, date, place, arabic, serif, progress, paper.name).joinToString("|")

    companion object {
        fun initial(kind: WidgetKind) = when (kind) {
            WidgetKind.Next -> Appearance(Treatment.Arch)
            WidgetKind.Player -> Appearance(Treatment.Halo)
            else -> Appearance()
        }

        fun decode(encoded: String): Appearance {
            val p = encoded.split('|')
            val paper = when {
                // Paper originally meant the plain theme. Preserve the look of already placed copies.
                p.size == 10 && p[0] == "1" -> if (p[1] == Treatment.Paper.name) PaperStyle.Plain else PaperStyle.Olive
                p.size == 11 && p[0] == "2" -> PaperStyle.valueOf(p[10])
                else -> error("Unsupported widget appearance version or field count: $encoded")
            }
            return Appearance(Treatment.valueOf(p[1]), ScenePicture.valueOf(p[2]), TimetableLayout.valueOf(p[3]),
                p[4].toBooleanStrict(), p[5].toBooleanStrict(), p[6].toBooleanStrict(), p[7].toBooleanStrict(),
                p[8].toBooleanStrict(), p[9].toBooleanStrict(), paper)
        }
    }
}
