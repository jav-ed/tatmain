package com.example.quran.feature.reciters.spoken

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.data.SpokenDownloads
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.LanguageMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.SpokenPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.language.words.SharedStatesText

/** Every language a translation is read aloud in, with its size or what of it is on the phone. A language opens the page where it is kept by surah or by juz. */
@Composable
fun SpokenLanguagesScreen(center: DownloadCenter, downloads: SpokenDownloads, streams: Boolean, onOpen: (TranslationVoice) -> Unit, onBack: () -> Unit) {
    val installed by center.installed.collectAsState()
    val sizes by produceState(emptyMap<String, Long>()) { value = downloads.sizes() }
    LazyPageScaffold(title = PlayerSpokenText.title, onBack = onBack) {
        item(key = "about") {
            QuranText(if (streams) PlayerSpokenText.streams else PlayerSpokenText.downloads, QuranTheme.typography.body, Modifier.padding(bottom = Spacing.s), color = QuranTheme.colors.textSecondary)
        }
        languageRows(installed.orEmpty(), sizes, onOpen)
    }
}

private fun LazyListScope.languageRows(installed: List<DownloadPack>, sizes: Map<String, Long>, onOpen: (TranslationVoice) -> Unit) {
    // What the reader got, as the row of the hub counts it: a juz also completes surahs, which nobody asked for by themselves.
    val here = installed.filter { it.kind == AssetKind.SpokenTranslation }.groupBy { SpokenPacks.voiceOf(it.id).id }
    items(TranslationVoices.all.sortedBy { it.languageName }, key = { it.id }) { voice ->
        Column {
            MenuRow(
                title = voice.languageName,
                subtitle = here[voice.id]?.let(::keptLine) ?: listOfNotNull(sizes[voice.id]?.let(::formatBytes), voice.ownName.takeIf { it != voice.languageName }).joinToString(" · "),
                onClick = { onOpen(voice) },
                subtitleColor = if (voice.id in here) QuranTheme.colors.ornamentText else QuranTheme.colors.textSecondary,
                mark = { LanguageMark(voice.sign, MARK) },
            )
            HairlineDivider()
        }
    }
}

/** "3 surahs and 1 juz on this phone". */
internal fun keptLine(own: List<DownloadPack>): String {
    val juz = own.count { SpokenPacks.isJuz(it.id) }
    val surahs = own.size - juz
    return PlayerSpokenText.keptHere(listOfNotNull(surahs.takeIf { it > 0 }?.let(SharedCountsText::surahs), juz.takeIf { it > 0 }?.let { SharedCountsText.juz(it) }).reduce(SharedStatesText::and))
}

private val MARK = 44.dp
