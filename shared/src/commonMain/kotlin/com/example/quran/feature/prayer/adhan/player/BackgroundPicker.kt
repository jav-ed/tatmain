package com.example.quran.feature.prayer.adhan.player

import androidx.compose.runtime.Composable
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.feature.prayer.adhan.settings.FollowHome
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.prayer.adhan.look.AdhanLook
import com.example.quran.core.prayer.adhan.look.AdhanPicture
import com.example.quran.core.design.scene.choice.gallery.BackgroundGrid
import com.example.quran.core.design.scene.choice.gallery.rememberBackgroundSelection

/** The voice player shares the gallery and download state, with a shortcut to follow Home. */
@Composable
internal fun BackgroundPicker(center: DownloadCenter, look: AdhanLook, home: HomeSettings, sky: SkyNow, change: ((AdhanLook) -> AdhanLook) -> Unit, close: () -> Unit) {
    val selection = rememberBackgroundSelection(center, look.picture?.picture) { picture ->
        change { it.copy(picture = AdhanPicture.of(it.sceneOf(home, ReadyPlaces.All).withPicture(picture))) }
        close()
    }
    BackgroundGrid(selection, sky, dark = true) {
        FollowHome(look.picture == null, dark = true) {
            selection.dismiss()
            change { it.copy(picture = null) }
            close()
        }
    }
}
