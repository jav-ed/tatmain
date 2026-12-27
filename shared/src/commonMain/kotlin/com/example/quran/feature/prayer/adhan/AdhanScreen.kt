package com.example.quran.feature.prayer.adhan

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.feature.prayer.adhan.player.controls.CallControls
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.scene.web.flag.FlagLayout
import com.example.quran.feature.prayer.adhan.player.ListeningTitle
import com.example.quran.feature.prayer.adhan.player.PhraseLayout
import com.example.quran.feature.prayer.adhan.player.controls.Waveform

/** The editor, a real call and a sound check share this stage. Stop stays outside any scrolling words. */
@Composable
internal fun AdhanScreen(
    prayer: Prayer?, timeText: String?, shown: AdhanShown?, showMeaning: Boolean,
    effects: Set<AdhanEffect>, calling: Boolean, onStop: (() -> Unit)?,
    footRoom: Dp = 0.dp, voice: AdhanVoice? = null, position: Int = 0, showWave: Boolean = true,
    quiet: Boolean = false, withFlag: Boolean = false, onReplay: (() -> Unit)? = null,
    editorFlag: FlagLayout.Editor? = null,
) {
    val type = QuranTheme.typography
    var center by remember { mutableStateOf<Offset?>(null) }
    if (AdhanEffect.LightFromTheCall in effects && calling)
        LightFromTheCall(center, Dusk.gold, !LocalSystemReducesMotion.current)
    BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = footRoom).safeDrawingPadding()) {
        val compact = maxHeight < 500.dp || isLargeText()
        // A short editor preview shows one complete phrase. Collapse the choices for the full reading.
        val layout = when {
            onStop != null && !compact -> PhraseLayout.Spacious
            onStop == null && !showWave && (isLargeText() || maxHeight < 320.dp || maxWidth < Spacing.narrowScreenBelow) ->
                PhraseLayout.PreviewLine
            else -> PhraseLayout.Standard
        }
        // The hoist is on the physical left, even when the interface reads right to left.
        val wide = maxWidth > maxHeight && withFlag
        val clear = when {
            wide -> Modifier.absolutePadding(left = minOf(maxWidth, Spacing.readingColumn) * .28f,
                right = minOf(maxWidth, Spacing.readingColumn) * .08f)
            withFlag && onStop != null -> Modifier.padding(top = maxHeight * .212f)
            else -> Modifier
        }
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize().align(Alignment.TopCenter)
            .padding(horizontal = Spacing.l), horizontalAlignment = Alignment.CenterHorizontally) {
            val pageName = if (prayer == null) PrayerAdhanPlayerText.test else PrayerNames.title(prayer)
            if (onStop == null) Row(Modifier.heightIn(min = Spacing.controlHeight)
                .onGloballyPositioned { editorFlag?.headingBottom = it.boundsInRoot().bottom }
                .padding(vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText(pageName, if (compact) type.entry else type.brand,
                    Modifier.semantics { heading() }, color = Dusk.ink)
                if (timeText != null) QuranText(timeText, type.body, color = Dusk.gold)
            }
            if (onStop != null) Row(Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight)
                .semantics { paneTitle = listOfNotNull(pageName, timeText).joinToString(", ") }, verticalAlignment = Alignment.CenterVertically) {
                if (!calling) QuranText(AdhanWords.CLOSE, type.body,
                    Modifier.clickable(role = Role.Button, onClick = onStop).heightIn(min = Spacing.touchTarget)
                        .padding(Spacing.m), color = Dusk.ink)
            }
            // The editor always measures the words first. Only the gap above them belongs to the flag.
            val preview = if (editorFlag == null) Modifier else Modifier
                .wrapContentHeight(BiasAlignment.Vertical(if (compact) .9f else .1f))
                .onGloballyPositioned { editorFlag.wordsTop = it.boundsInRoot().top }
            Box(Modifier.weight(1f).fillMaxWidth().then(clear).then(preview)
                .onGloballyPositioned { center = it.boundsInRoot().center },
                contentAlignment = BiasAlignment(0f, when { wide -> -.56f; onStop == null -> -.08f; withFlag -> -.50f; else -> .05f })) {
                when {
                    !calling && onReplay == null -> QuranText(AdhanWords.ENDED, type.entry, color = Dusk.ink)
                    shown is AdhanShown.Timed -> ListeningTitle("", "", shown.timeline, { position }, showMeaning,
                        scrolls = true, minimal = true, finished = !calling, layout = layout)
                    shown is AdhanShown.Whole -> Column(Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        for (line in shown.lines) {
                            QuranText(line.arabic, type.arabicWords, color = Dusk.ink, textAlign = TextAlign.Center)
                            QuranText(line.transliteration, type.body, color = Dusk.ink, textAlign = TextAlign.Center)
                            if (showMeaning) QuranText(line.meaning, type.caption, color = Dusk.quiet, textAlign = TextAlign.Center)
                        }
                    }
                    else -> if (voice != null) QuranText(AdhanWords.CALL, type.entry, color = Dusk.ink)
                }
            }
            if (onStop == null && showWave && voice != null && !compact) {
                Spacer(Modifier.height(Spacing.s))
                Waveform(voice, Dusk.gold, Dusk.quiet) { (position.toFloat() / voice.lengthMs).coerceIn(0f, 1f) }
            }
            if (onStop != null && (calling || onReplay != null)) {
                CallControls(quiet && calling, compact, prayer == null, voice, position, onStop, onReplay)
            }
            Spacer(Modifier.height(Spacing.l))
        }
    }
}
