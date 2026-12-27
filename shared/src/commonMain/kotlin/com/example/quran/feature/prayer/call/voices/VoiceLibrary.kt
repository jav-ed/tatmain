package com.example.quran.feature.prayer.call.voices

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.selection.ChoiceChips
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.window.SceneBand
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.call.CallPageWords

internal enum class VoiceFilter(private val labelWords: () -> String) {
    All({ PrayerCallPageText.all }), Fajr({ PrayerNamesText.fajr }), Offline({ PrayerCallPageText.onDevice }), Saved({ PrayerCallPageText.savedVoices });

    val label: String get() = labelWords()
}

// A search and the Fajr chip should explain the same recordings. Neither selects a prayer.
private fun String.voiceSearchTerm(): String = trim().let { if (it.equals("Fajar", true)) Prayer.FAJR.name else it }

internal val SheetState.browsingFajr: Boolean
    get() = prayer == Prayer.FAJR || filter == VoiceFilter.Fajr ||
        (prayer == null && query.voiceSearchTerm().let { it.length >= 2 && Prayer.FAJR.name.contains(it, true) })

internal fun SheetState.voiceHint(voice: AdhanVoice, settings: CallSettings): String? = when {
    browsingFajr && voice.optionalForFajr(Prayer.FAJR) -> CallPageWords.FAJR_NOTE
    voice.id == settings.defaultVoiceId -> PrayerCallPageText.default
    else -> null
}

// Count, display and download the very same selection. A specific prayer never offers incompatible recordings.
internal fun SheetState.visibleVoices(
    catalogue: List<AdhanVoice>, settings: CallSettings, states: Map<String, PackState>, removing: Set<String>,
): List<AdhanVoice> {
    val term = query.voiceSearchTerm()
    val fajrFirst = browsingFajr
    return catalogue.filter { voice ->
        (prayer == null || voice.canChooseFor(prayer)) && when (filter) {
            VoiceFilter.All -> true
            VoiceFilter.Fajr -> voice.canChooseFor(Prayer.FAJR)
            VoiceFilter.Offline -> states[voice.pack.id] == PackState.Ready && voice.pack.id !in removing
            VoiceFilter.Saved -> voice.id in settings.favouriteVoices
        } && (term.isEmpty() || voice.name.contains(term, true) || voice.author.contains(term, true) ||
            voice.sourceTitle.contains(term, true) || voice.fits().any { it.name.contains(term, true) })
    }.sortedBy { voice ->
        // Lead with named muezzins and locations. Keep original credit names on all recordings.
        when {
            prayer != null && settings.voiceIds[prayer] == voice.id -> 0
            fajrFirst && voice.supports(Prayer.FAJR) -> 1
            voice.id == settings.defaultVoiceId -> 2
            voice.pack.provider == DataProvider.AlAdhan -> 3
            voice.supports(Prayer.FAJR) -> 4
            voice.author != voice.name -> 5
            else -> 6
        }
    }
}

@Composable
internal fun LibraryHeader(sheets: SoundSheets, canSearch: Boolean) {
    val title = sheets.prayer?.let { CallPageWords.soundTitle(it) } ?: CallPageWords.VOICES_TITLE
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (sheets.library.searching) {
            val focus = remember { FocusRequester() }
            IconSymbolButton(LucideIcons.ArrowLeft, PrayerCallPageText.closeSearch, { sheets.search("", false) })
            SearchField(sheets.library.query, { sheets.search(it) }, PrayerCallPageText.search, modifier = Modifier.weight(1f).focusRequester(focus))
            LaunchedEffect(focus) { focus.requestFocus() }
        } else {
            QuranText(title, QuranTheme.typography.title, modifier = Modifier.weight(1f))
            if (canSearch) IconSymbolButton(LucideIcons.Search, PrayerCallPageText.search, { sheets.search("") })
            IconSymbolButton(LucideIcons.X, PrayerCallPageText.closeVoices, sheets::close)
        }
    }
}

@Composable
internal fun VoiceFilters(sheets: SoundSheets) {
    ChoiceChips(Modifier.padding(vertical = Spacing.s)) {
        VoiceFilter.entries.forEach { item ->
            ChoiceChip(item.label, sheets.library.filter == item, { sheets.filter(item) })
        }
    }
}

@Composable
internal fun VoiceLandscape(window: SceneView, ready: Boolean) {
    SceneBand(window, sides = 0.dp, top = 0.dp, land = Spacing.controlHeight, modifier = Modifier.clip(ControlStyle.featureCard), intoPaper = false) { ink ->
        Column(Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.l, top = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(PrayerCallPageText.listenAndChoose, QuranTheme.typography.entry, color = ink.ink)
            val line = if (ready) PrayerCallPageText.listeningOnly else PrayerCallPageText.getToHear
            QuranText(line, QuranTheme.typography.caption, color = ink.inkQuiet)
        }
    }
}
