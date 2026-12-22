package com.example.quran.core.design.backdrop.scene

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.shownSky
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.scene.Scene

/** The scene of the Home behind a page of text, with the light of this moment. Unlike a [com.example.quran.core.design.scene.window.SceneView], which is one still frame, it may move. */
@Immutable
class PageScene private constructor(val scene: Scene, val sky: SkyNow) {
    companion object {
        /** Null for the quiet page of the theme: it is paper, and paper behind the page is the plain page. */
        fun of(scene: Scene, sky: SkyNow): PageScene? = if (scene.picture.usesTheme) null else PageScene(scene, sky)
    }
}

/** The scenes a page can stand over: the reader's own of the Home (null while the Home is paper) and the painted lake of Stillwater (null while it is not on the phone, the page is plain until then). */
@Immutable
class PageScenes(val home: PageScene?, val lake: PageScene?) {
    fun of(background: ReaderBackground): PageScene? = when (background) {
        ReaderBackground.HomeScene -> home
        ReaderBackground.Stillwater -> lake
        ReaderBackground.Plain, ReaderBackground.Pattern, ReaderBackground.OliveGrove -> null
    }
}

/** The scenes of the reading backgrounds. An entry that shows such a background provides them (WithPageScene), so the sky is followed only while such a page is open. */
val LocalPageScenes = compositionLocalOf<PageScenes> { error("The scenes behind the page are missing: wrap the entry in WithPageScene { }") }

/** Draws [page] behind words: without the shade the Home has for its own, and at half the pace, because every picture of it draws the page of words again. A [card] is one still frame. */
@Composable
internal fun SceneBehindPage(page: PageScene, animate: Boolean, modifier: Modifier = Modifier, card: Boolean = false) =
    SceneBackdrop(page.scene, shownSky(page.scene, page.sky.moment), page.sky.moon, animate, modifier, card, behindText = true)
