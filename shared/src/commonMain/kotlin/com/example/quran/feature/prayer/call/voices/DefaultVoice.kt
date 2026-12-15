package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.CallPageWords

@Composable
internal fun DefaultVoiceRow(call: CallControl, onOpen: () -> Unit) {
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val name = voices?.let { AdhanVoices.defaultVoice(call.settings.defaultVoiceId, it).name }
    MenuRow(CallPageWords.DEFAULT_VOICE, name ?: CallPageWords.LOADING_VOICE, onOpen, icon = LucideIcons.AudioLines, preview = {
        if (!isLargeText()) QuranText("Change", QuranTheme.typography.label, color = QuranTheme.colors.accent)
    })
}

// A preference alone never downloads a file, requests notification access or changes a call.
@Composable
internal fun ColumnScope.DefaultVoiceChoices(call: CallControl, voices: List<AdhanVoice>, close: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuranText(CallPageWords.DEFAULT_VOICE, QuranTheme.typography.title, modifier = Modifier.weight(1f))
        IconSymbolButton(LucideIcons.X, "Close default adhan", close)
    }
    QuranText("For Dhuhr, Asr, Maghrib and Isha. Your existing choices stay the same.",
        QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        voices.filter { it.canBeDefault }.forEachIndexed { index, voice ->
            if (index > 0) HairlineDivider()
            ChoiceRow(voice.name, call.settings.defaultVoiceId == voice.id, {
                call.change { it.copy(defaultVoiceId = voice.id) }
                close()
            })
        }
    }
}
