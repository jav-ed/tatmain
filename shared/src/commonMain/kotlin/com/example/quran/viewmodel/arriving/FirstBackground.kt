package com.example.quran.viewmodel.arriving

import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.scene.FIRST_PICTURE
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.viewmodel.SavedChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Gives a new reader the first background (owner, 2026-12-24): [FIRST_PICTURE] becomes the choice of the home at once and its download is asked for, so it opens on the home by itself when it is
 * here. The welcome page shows it with its progress and offers others. Call it after the install of the Quran text has started: the center runs one pack at a time in the order asked, and the
 * text comes first. A home that already has a choice of its own (a restored backup) keeps it.
 */
internal fun CoroutineScope.bringFirstBackground(center: DownloadCenter, home: SavedChoice<HomeSettings>) {
    launch {
        if (home.state.value.picture != STARTING_SCENE.picture) return@launch
        home.update { it.withPicture(FIRST_PICTURE) }
        center.get(checkNotNull(FIRST_PICTURE.packId) { "The first background $FIRST_PICTURE has no download" })
    }
}

/**
 * The same picture behind the reading of a new reader (owner, 2026-12-27: the plain page was all they met). It stands still there: nothing moves behind the words and it costs no battery.
 * The welcome shows the switch, and a reader who skips it finds it in the settings. A background that is already chosen stays.
 */
internal fun ReadingSettings.withFirstBackground(): ReadingSettings =
    if (background == ReaderBackground.Plain) copy(background = ReaderBackground.HomeScene, animateBackground = false) else this
