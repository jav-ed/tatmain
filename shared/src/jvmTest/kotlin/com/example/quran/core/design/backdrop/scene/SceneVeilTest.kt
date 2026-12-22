package com.example.quran.core.design.backdrop.scene

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.contrastRatio
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import kotlin.test.Test
import kotlin.test.assertTrue

class SceneVeilTest {
    /** The translation of the recited ayah has the weakest ground of the page: the scene, the veil and the gold of the highlight. */
    @Test
    fun smallWordsReadOnEverySceneAlsoUnderTheHighlight() {
        val weak = mutableListOf<String>()
        val veils = mutableListOf<String>()
        for (theme in AppTheme.entries) for (picture in ScenePicture.entries) for (tone in listOf(SkyTone.Night, SkyTone.Dawn, SkyTone.Day, SkyTone.Dusk)) {
            val page = PageScene.of(Scene(picture, SceneLight.SunAndMoon, SceneMovement.None), SkyNow(SkyMoment.Unset.withTone(tone), MoonPhase.of(0), day = null)) ?: continue
            // The page of the reader and the full view of the player.
            for ((view, colors) in listOf("page" to theme.colors.over(page), "full" to theme.colors.onFullScene(page))) {
                val grounds = colors.grounds(listOf(picture.brightest(shownSky(page.scene, page.sky.moment).tone), Color.Black))
                for ((name, ink) in listOf("quiet" to colors.textSecondary, "gold" to colors.ornamentText)) {
                    val contrast = grounds.minOf { contrastRatio(ink.compositeOver(it), it) }
                    if (contrast < 4.5) weak += "$theme $view over $picture, lit ${tone.lit}, veil ${colors.veil.alpha}: $name words $contrast"
                }
                veils += "$view $theme ${if (theme.colors.isDark) "dark" else "light"} $picture ${tone.lit} ${colors.veil.alpha}"
            }
        }
        println(veils.joinToString("\n", "VEILS\n"))
        assertTrue(weak.isEmpty(), "The quiet words are too weak in ${weak.size} cases:\n${weak.joinToString("\n")}")
    }
}
