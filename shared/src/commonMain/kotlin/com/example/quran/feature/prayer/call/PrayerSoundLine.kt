package com.example.quran.feature.prayer.call

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/**
 * What [called] sounds with, as a line that opens the sheet of its sound ([onOpen]): the name of its adhan voice or the quiet notice, and under it, when the voice is no longer on the phone, that it
 * must be downloaded again before the prayer can play it. On the page of the call and on the adhan's own settings page, so the two never say it differently. [voices] is null while the catalogue is
 * read; [installed] holds the state of every download by its id.
 */
@Composable
fun PrayerSoundLine(called: Prayer, call: CallControl, voices: List<AdhanVoice>?, installed: Map<String, PackState>?, onOpen: () -> Unit) {
    val adhan = call.settings.kindOf(called) == CallKind.Adhan
    val voiceId = call.settings.voiceIds[called]
    val voice = if (adhan) voices?.let { list ->
        checkNotNull(list.firstOrNull { it.id == voiceId }) { "Selected adhan voice $voiceId is absent from the catalogue" }
    } else null
    val selected = if (adhan) voice?.name ?: CallPageWords.LOADING_VOICE else "Quiet notice"
    TextButton("${PrayerNames.title(called)} sound: $selected", onOpen, atStart = true)
    if (voice?.optionalForFajr(called) == true) {
        QuranText(CallPageWords.FAJR_NOTE, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
    if (called in call.settings.retiredChoices) {
        QuranText("This recording is no longer available. You’ll get a quiet notice unless you choose another voice.",
            QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
    if (adhan && installed?.get("adhan:$voiceId") != PackState.Ready) {
        QuranText("Download $selected again before this prayer can play the adhan.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}
