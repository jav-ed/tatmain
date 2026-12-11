package com.example.quran.core.design.scene.choice

import com.example.quran.core.scene.SceneLight
import com.example.quran.core.home.HomeSettings

/** The parts of choosing the starting picture, one tab each in the sheet of its page. */
internal enum class PictureTab(val label: String) {
    Looks("Looks"),
    Picture("Picture"),
    Light("Light"),
    Movement("Movement"),
    Hour("Hour");

    companion object {
        /**
         * The tabs the choices so far offer, in the order of the sheet: the finished looks come first as a way to start, then the picture. The light and the movement are offered only for a picture that
         * follows the light (the others have no sky to turn and nothing to move), and the hour is tried only where the sky follows it (a fixed light does not), so no tab leads to a choice that does nothing.
         */
        fun offeredFor(settings: HomeSettings): List<PictureTab> = buildList {
            add(Looks)
            add(Picture)
            if (!settings.picture.followsLight) return@buildList
            add(Light)
            add(Movement)
            if (settings.light != SceneLight.Fixed) add(Hour)
        }
    }
}
