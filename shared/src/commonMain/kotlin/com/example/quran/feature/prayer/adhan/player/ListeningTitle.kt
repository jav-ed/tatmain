package com.example.quran.feature.prayer.adhan.player

import com.example.quran.core.design.scene.web.Dusk
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.adhan.words.ListeningTimeline

internal enum class PhraseLayout { PreviewLine, Standard, Spacious }

@Composable
internal fun ListeningTitle(
    name: String, fit: String, timeline: ListeningTimeline?, position: () -> Int, showMeaning: Boolean,
    scrolls: Boolean, minimal: Boolean = false, finished: Boolean = false,
    layout: PhraseLayout = PhraseLayout.Standard,
) {
    val type = QuranTheme.typography
    val scale = LocalDensity.current.fontScale
    // Read through derived states: a tick recomposes the title only when the phrase or the lit word changes.
    val read by rememberUpdatedState(position)
    val index by remember(timeline) { derivedStateOf { timeline?.indexAt(read()) ?: 0 } }
    Column(
        Modifier.fillMaxWidth().then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        if (timeline == null) {
            QuranText(name, type.brand, color = Dusk.ink, textAlign = TextAlign.Center)
            if (fit.isNotBlank()) QuranText(fit, type.body, color = Dusk.quiet, textAlign = TextAlign.Center)
        } else if (index == timeline.cues.size) {
            QuranText(PrayerAdhanPlayerText.end, type.entry, color = Dusk.quiet, textAlign = TextAlign.Center)
        } else {
            Crossfade(index, animationSpec = motionSpec(), label = "Adhan phrase") { at ->
                val cue = timeline.cues[at]
                val word by remember(cue, finished) { derivedStateOf { if (finished) -1 else cue.wordAt(read()) } }
                val short = layout == PhraseLayout.Spacious && cue.arabicRanges.size <= 3
                val arabic = type.surahTitle
                val title = if (short) arabic.copy(fontSize = arabic.fontSize * 1.25f, lineHeight = arabic.lineHeight * 1.25f) else arabic
                val shadow = androidx.compose.ui.graphics.Shadow(Dusk.lake, blurRadius = 6f)
                val latin = type.entry.copy(fontSize = if (short) type.entry.fontSize * 1.14f else type.entry.fontSize, shadow = shadow)
                val ink = if (word < 0) Dusk.ink else Dusk.line
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) lines@{
                    val words = illuminate(cue.phrase.arabic, cue.arabicRanges.getOrNull(word))
                    if (layout == PhraseLayout.PreviewLine) {
                        FitText(words, title, color = ink, textAlign = TextAlign.Center)
                        return@lines
                    }
                    QuranText(words, title.forTextScale(scale), color = ink, textAlign = TextAlign.Center)
                    QuranText(illuminate(cue.phrase.transliteration, cue.latinRanges.getOrNull(word)), latin,
                        color = ink, textAlign = TextAlign.Center)
                    if (showMeaning) QuranText(cue.phrase.meaning, type.body.copy(shadow = shadow), color = Dusk.line, textAlign = TextAlign.Center)
                }
            }
            if (!minimal) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                timeline.cues.indices.forEach { step ->
                    val active = step == index
                    Spacer(Modifier.size(if (active) Spacing.l else Spacing.xs, Spacing.xs)
                        .background(if (active) Dusk.gold else Dusk.quiet.copy(alpha = .45f), CircleShape))
                }
            }
        }
    }
}

// Apply color to original indices. Reassembling the line would change spaces and joined Latin spans.
private fun illuminate(original: String, active: IntRange?) = buildAnnotatedString {
    append(original)
    if (active != null) addStyle(SpanStyle(color = Dusk.gold, shadow = androidx.compose.ui.graphics.Shadow(Dusk.lake, blurRadius = 6f)), active.first, active.last + 1)
}

@Composable
internal fun PhraseList(timeline: ListeningTimeline, index: Int, onJump: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    val type = QuranTheme.typography
    LazyColumn(Modifier.fillMaxSize().background(Dusk.sky.copy(alpha = .87f)), state = state) {
        itemsIndexed(timeline.cues) { at, cue ->
            val ink = if (at == index) Dusk.gold else Dusk.ink
            Row(Modifier.fillMaxWidth().semantics { selected = at == index }
                .clickable(role = Role.Button) { onJump(cue.startMs) }.heightIn(min = Spacing.controlHeight)
                .padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText((at + 1).toString(), type.label, color = Dusk.quiet)
                QuranText(cue.phrase.transliteration, type.body, Modifier.weight(1f), color = ink)
                QuranText(adhanClock(cue.startMs), type.caption, color = ink)
            }
        }
    }
}
