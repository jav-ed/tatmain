package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer

internal data class SoundChoice(val name: String, val matchesDefault: Boolean, val note: String?)

// “Default” describes a match today. Choosing a new default must never reassign an existing prayer.
internal fun CallSettings.soundChoice(
    prayer: Prayer, voices: List<AdhanVoice>?, installed: Map<String, PackState>?,
): SoundChoice {
    if (kindOf(prayer) == CallKind.Notice) {
        val note = if (prayer in retiredChoices)
            PrayerCallPageText.retired else null
        return SoundChoice(PrayerCallPageText.quietNotice, false, note)
    }
    check(kindOf(prayer) == CallKind.Adhan) { "Cannot show a sound for a disabled prayer: $prayer" }
    val id = voiceIds.getValue(prayer)
    if (voices == null) return SoundChoice(CallPageWords.LOADING_VOICE, false, null)
    val voice = checkNotNull(voices.firstOrNull { it.id == id }) { "Selected adhan voice $id is absent from the catalogue" }
    val missing = installed?.get(voice.pack.id) != PackState.Ready
    val note = listOfNotNull(
        CallPageWords.FAJR_NOTE.takeIf { voice.optionalForFajr(prayer) },
        if (missing) PrayerCallPageText.downloadAgain(voice.name) else null,
    ).joinToString("\n").ifEmpty { null }
    // Fajr is always an explicit choice, even when the same recording is the regular default.
    val matchesDefault = prayer in CallSettings.REGULAR && id == defaultVoiceId && !missing
    return SoundChoice(voice.name, matchesDefault, note)
}

@Composable
internal fun PrayerSoundPicker(prayer: Prayer, sound: SoundChoice, onOpen: () -> Unit) {
    val colors = QuranTheme.colors
    val label = PrayerCallPageText.soundOf(PrayerNames.title(prayer), sound.name)
    Row(Modifier.heightIn(min = Spacing.touchTarget).clickable(role = Role.Button, onClick = onOpen)
        .clearAndSetSemantics { contentDescription = label }.padding(horizontal = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        QuranText(if (sound.matchesDefault) PrayerCallPageText.default else sound.name, QuranTheme.typography.label,
            Modifier.weight(1f, fill = false), color = colors.accent, textAlign = TextAlign.End)
        LucideIcon(LucideIcons.ChevronDown, colors.accent, size = IconSize.small)
    }
}

/** The appearance editor has no default-voice header. Name the selected voice in full there. */
@Composable
internal fun PrayerSoundLine(called: Prayer, call: CallControl, voices: List<AdhanVoice>?, installed: Map<String, PackState>?, onOpen: () -> Unit) {
    val sound = call.settings.soundChoice(called, voices, installed)
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val name = PrayerNames.title(called)
    val large = isLargeText()
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget)
        .clickable(role = Role.Button, onClickLabel = PrayerCallPageText.changeSound(name), onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Column(Modifier.weight(1f)) {
            QuranText(name, type.body)
            if (large) QuranText(sound.name, type.label, color = colors.accent)
        }
        if (!large) QuranText(sound.name, type.label, Modifier.weight(1.6f), color = colors.accent, textAlign = TextAlign.End)
        LucideIcon(LucideIcons.ChevronDown, colors.accent, size = IconSize.small)
    }
    sound.note?.let { QuranText(it, type.caption, color = colors.textSecondary) }
}
