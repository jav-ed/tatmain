package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.PrayerCallTestText
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanPlayer
import com.example.quran.core.prayer.adhan.isCall

/**
 * What the screen says while the phone sounds a call at its time: that it plays, and the one word that stops it. A reader's own preview is not said here, it has its player in the sheet.
 * [withFailure] adds the reason a call could not play, with the word that dismisses it, for the page of the call, where the reader looks for it; the sheet shows a failed preview on its own row.
 */
@Composable
internal fun CallStatusLine(player: AdhanPlayer, withFailure: Boolean) {
    val status by player.state.collectAsState()
    val (words, action) = when {
        status.testing -> PrayerCallTestText.testing to PrayerCallPageText.stopTest
        status.isCall -> (if (status is AdhanPlayback.Loading) PrayerCallPageText.preparingCall else PrayerCallPageText.callPlaying) to PrayerCallPageText.stopAdhan
        withFailure && status is AdhanPlayback.Failed -> (status as AdhanPlayback.Failed).reason to PrayerCallPageText.dismiss
        else -> return
    }
    Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
        QuranText(words, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.weight(1f))
        TextButton(action, player::stop)
    }
}
