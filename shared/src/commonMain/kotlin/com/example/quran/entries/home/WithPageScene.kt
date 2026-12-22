package com.example.quran.entries.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.design.backdrop.scene.LocalPageScenes
import com.example.quran.core.design.backdrop.scene.PageScene
import com.example.quran.core.design.backdrop.scene.PageScenes
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.entries.ScreenWiring

/**
 * Gives the pages that show a reading background its scenes at this hour: that of the Home (the starting scene while the chosen one is not on the phone) and the lake of Stillwater, which is fetched
 * once the reader has chosen it. Until it is here the page is plain.
 */
@Composable
internal fun ScreenWiring.WithPageScene(content: @Composable () -> Unit) {
    val sky = rememberHomeMoment(prayer, calendar).sky
    val ready = readyPlaces()
    val scene = home.settings.drawableWith(ready).scene
    val lakeReady = ready.has(LAKE.picture)
    val downloads = state.downloads
    val wanted = state.settings.background == ReaderBackground.Stillwater && !lakeReady
    LaunchedEffect(wanted, downloads) { if (wanted) downloads?.get(checkNotNull(LAKE.picture.packId) { "The painted lake has no download" }) }
    val scenes = remember(scene, lakeReady, sky) { PageScenes(PageScene.of(scene, sky), if (lakeReady) PageScene.of(LAKE, sky) else null) }
    CompositionLocalProvider(LocalPageScenes provides scenes, content = content)
}

private val LAKE = Scene(ScenePicture.MountainLake, SceneLight.SunAndMoon, ScenePicture.MountainLake.ownMovement)
