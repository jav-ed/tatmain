package com.example.quran.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.quran.core.design.components.overview.OverviewSlides
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.ScenePicture

/** What the pages of the home need from the app: the reader's choices as they are now and the way to change them (the app keeps and saves them). */
class HomeControl(
    val settings: HomeSettings,
    val slides: OverviewSlides<HomeContent>,
    val change: ((HomeSettings) -> HomeSettings) -> Unit,
    /** The picture the reader chose. [settings] holds the starting picture in its place while its download is not here. */
    val chosen: ScenePicture,
)

// A reassigned slide follows its destination. Yours is a collection of links with no page of its own.
private fun fillsScreen(content: HomeContent) = content != HomeContent.Yours && content != HomeContent.Nothing

@Composable
internal fun rememberHomeSlides(): OverviewSlides<HomeContent> {
    val saver = remember { OverviewSlides.saver<HomeContent>({ null }, { it.name }, HomeContent::valueOf, ::fillsScreen) }
    return rememberSaveable(saver = saver) { OverviewSlides({ null }, ::fillsScreen) }
}
