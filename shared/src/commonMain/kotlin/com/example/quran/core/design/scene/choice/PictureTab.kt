package com.example.quran.core.design.scene.choice

import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.home.HomeSettings

/**
 * The parts of choosing the background, one tab each in the sheet of its page. The presets and the scenes were one list twice (owner, 2026-12-18: "basically, it's the same thing. We should just
 * simply call it background"), so a background is chosen with its own movement and the light and the motion change it afterwards.
 */
internal enum class PictureTab(private val labelWords: () -> String) {
    Picture({ DownloadsKindsText.background }),
    Light({ LookScenesText.light }),
    Movement({ LookScenesText.motion });

    val label: String get() = labelWords()

    companion object {
        /**
         * The tabs the choices so far offer, in the order of the sheet: the background first. The light is offered only for a picture that follows it (a website background keeps its own), the
         * motion only for a picture that moves, and the hour is tried only where the sky follows it (a fixed light does not), so no tab leads to a choice that does nothing.
         */
        fun previewsTime(settings: HomeSettings) = settings.picture.followsLight && settings.light == SceneLight.SunAndMoon

        fun offeredFor(settings: HomeSettings): List<PictureTab> = buildList {
            val picture = settings.picture
            add(Picture)
            if (picture.followsLight) add(Light)
            if (picture.movements.size > 1) add(Movement)
        }
    }
}
