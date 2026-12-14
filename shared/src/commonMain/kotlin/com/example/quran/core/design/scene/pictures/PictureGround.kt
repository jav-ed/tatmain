package com.example.quran.core.design.scene.pictures

import androidx.compose.ui.graphics.Color
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.pictures.whole.LATTICE_GROUND
import com.example.quran.core.design.scene.pictures.whole.SUNDIAL_GROUND
import com.example.quran.core.design.scene.time.InkSubject
import com.example.quran.core.design.scene.time.SkyTone

/**
 * What the ink finder ([com.example.quran.core.design.scene.time.SceneInk]) needs to know of a drawn picture: the color behind the words at a share of the height ([behind], which depends on
 * the light of the moment), the color of what stands under the prayer line at the bottom of the screen ([underPrayerLine]) and, for a picture with a tree or palms that could lie behind the
 * words once the date grows with the text size, that [subject] and the share of the height where it begins ([subjectTop]).
 */
internal class PictureGround(
    val behind: (SkyTone, Float) -> Color,
    val underPrayerLine: (SkyTone) -> Color,
    private val subject: ((SkyTone) -> Color)? = null,
    val subjectTop: Float = 1f,
) {
    /** The subject of the picture under [tone], or null when the picture has none that reaches the words. */
    fun subjectIn(tone: SkyTone): InkSubject? = subject?.let { InkSubject(it(tone), subjectTop) }
}

/** The ground of a picture whose sky blends from the top of the screen down to [horizon] (a share of the height). */
internal fun skyGround(horizon: Float, underPrayerLine: (SkyTone) -> Color, subject: ((SkyTone) -> Color)? = null, subjectTop: Float = 1f): PictureGround =
    PictureGround({ tone, share -> tone.skyAt(share, horizon) }, underPrayerLine, subject, subjectTop)

/** The ground of a picture that is drawn in the light; a picture on the paper of the theme has none, so asking for it is a mistake. */
internal fun ScenePicture.ground(): PictureGround = when (this) {
    ScenePicture.Dunes, ScenePicture.Stillwater, ScenePicture.Oasis, ScenePicture.Tree, ScenePicture.OliveTree, ScenePicture.Plant, ScenePicture.Poster, ScenePicture.Town, ScenePicture.Valley, ScenePicture.Coast, ScenePicture.Courtyard,
    ScenePicture.Moon -> skyScene().ground
    ScenePicture.Sundial -> SUNDIAL_GROUND
    ScenePicture.Lattice -> LATTICE_GROUND
    ScenePicture.Grove, ScenePicture.Pattern, ScenePicture.Quiet -> error("$this is drawn on the paper of the theme and has no sky to measure the ink on")
}
