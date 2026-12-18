package com.example.quran.core.design.scene.web

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.scene.time.mixed
import com.example.quran.core.scene.web.WebPlace

/**
 * What stands behind the home's words on a website background, measured on its upright frame as the home crops it (2026-12-18, the mean color where the date stands, a fifth to a third
 * down the screen, and where the line about the next prayer stands, four fifths down). The skies are all dark behind the date; the floors of Makkah and Madinah are bright behind the
 * prayer line, so the home lays a shade there ([HOME_SHADE_AT_LINE]), and the color behind that line is measured under it. A background painted again is measured again.
 */
internal fun WebPlace.behindDate(): Color = when (this) {
    WebPlace.Aqsa -> Color(0xFF0F2667)
    WebPlace.AqsaBlue -> Color(0xFF0F275D)
    WebPlace.Makkah -> Color(0xFF012237)
    WebPlace.Madinah -> Color(0xFF494496)
    WebPlace.Java -> Color(0xFF013234)
    WebPlace.Sahel -> Color(0xFF200E23)
    WebPlace.Andalusia -> Color(0xFF000C31)
    WebPlace.Dusk -> Color(0xFF01212C)
    WebPlace.Fjord -> Color(0xFF020E1F)
}

internal fun WebPlace.behindPrayerLine(): Color = mixed(
    when (this) {
        WebPlace.Aqsa -> Color(0xFF2F2628)
        WebPlace.AqsaBlue -> Color(0xFF2B2725)
        WebPlace.Makkah -> Color(0xFF6A6969)
        WebPlace.Madinah -> Color(0xFFD0936C)
        WebPlace.Java -> Color(0xFF214E39)
        WebPlace.Sahel -> Color(0xFF531F20)
        WebPlace.Andalusia -> Color(0xFF29252D)
        WebPlace.Dusk -> Color(0xFF102A2B)
        WebPlace.Fjord -> Color(0xFF08182C)
    },
    Dusk.lake, HOME_SHADE_AT_LINE,
)

/** How strong the home's shade is where the prayer line stands; [PlacePicture] lays it from three fifths of the height down. */
internal const val HOME_SHADE_AT_LINE = .72f
