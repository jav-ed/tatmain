package com.example.quran.feature.player.full

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.audio.LitWord
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.backdrop.scene.PageScene
import com.example.quran.core.design.backdrop.scene.SceneBehindPage
import com.example.quran.core.design.backdrop.scene.onFullScene
import com.example.quran.core.design.backdrop.scene.softVeil
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.motion.rememberPlayerVisibility
import com.example.quran.core.design.theme.ClaimFullScreen
import com.example.quran.core.design.theme.PageColors
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.player.sheet.TransportActions
import com.example.quran.feature.player.sheet.face.Transport
import com.example.quran.feature.player.sheet.face.headline

/** What a screen reader says for the way out of the full view. */
val CLOSE_FULL_SCREEN: String get() = PlayerControlsText.closeFull

/**
 * The full view for listening (owner, 2026-12-22): the scene of the Home over the whole window and one ayah at a time on it, with its lit word and its translation. The controls rest after a while and any
 * touch brings them back; the words keep their place meanwhile, so nothing jumps. [ayah] draws an ayah with the reader's own pieces and is made by the entry that joins the two. [page] is null where the
 * home is paper: then the ayah stands on the paper of the theme. A recording without ayah marks shows the name of its surah, never an ayah on a guess.
 */
@Composable
internal fun FullPlayer(state: PlayerState.Playing, surahName: String, actions: TransportActions, page: PageScene?, word: () -> LitWord?, ayah: AyahWords, onClose: () -> Unit) {
    ClaimFullScreen()
    val theme = QuranTheme.colors
    PageColors(remember(theme, page) { if (page == null) theme else theme.onFullScene(page) }) {
        val colors = QuranTheme.colors
        SystemBarsFor(colors.isDark)
        var scrubbed by remember { mutableStateOf<Int?>(null) }
        val visibility = rememberPlayerVisibility(held = !state.isPlaying || scrubbed != null)
        val quiet = visibility.quiet
        val shown by animateFloatAsState(if (quiet) 0f else 1f, motionSpec(if (quiet) Motion.TRAVEL_MILLIS else Motion.STANDARD_MILLIS))
        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = onClose)
        Box(Modifier.fillMaxSize().background(colors.background).then(visibility.observe).semantics { paneTitle = PlayerControlsText.listening }) {
            if (page != null) SceneBehindPage(page, animate = state.isPlaying && !LocalSystemReducesMotion.current)
            val veil = if (page == null) colors.background.copy(alpha = 0f) else colors.veil
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Resting(quiet, { shown }, visibility::reveal, Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().softVeil(veil, above = 0.dp), contentAlignment = Alignment.TopCenter) {
                        Head(surahName, headline(state, scrubbed), onClose)
                    }
                }
                val fade = motionSpec<Float>(Motion.SLOW_MILLIS)
                val place = AyahRef(state.ayah.surah, scrubbed ?: state.ayah.ayah).takeIf { state.following }
                AnimatedContent(place, Modifier.weight(1f).fillMaxWidth(), transitionSpec = { (fadeIn(fade) togetherWith fadeOut(fade)).using(null) }, contentAlignment = Alignment.Center, label = "full view ayah") { at ->
                    if (at == null) SurahAlone(surahName, state.voiceName, veil) else WordsStage(at, word, veil, ayah)
                }
                Resting(quiet, { shown }, visibility::reveal, Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().softVeil(veil, below = 0.dp), contentAlignment = Alignment.TopCenter) {
                        Transport(
                            state, { scrubbed = it }, actions,
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)).widthIn(max = Spacing.readingColumn).padding(horizontal = Spacing.l).padding(top = Spacing.s, bottom = Spacing.l),
                        )
                    }
                }
            }
        }
    }
}

// The controls fade and keep their room. While they rest the first touch only brings them back, even where a button lies under the finger.
@Composable
private fun Resting(quiet: Boolean, shown: () -> Float, reveal: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier) {
        Box(Modifier.fillMaxWidth().graphicsLayer { alpha = shown() }.then(if (quiet) Modifier.clearAndSetSemantics { } else Modifier)) { content() }
        if (quiet) Box(Modifier.matchParentSize().semantics { contentDescription = PlayerControlsText.showControls }.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = reveal))
    }
}

@Composable
private fun Head(surahName: String, line: String, onClose: () -> Unit) {
    val colors = QuranTheme.colors
    Row(
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).widthIn(max = Spacing.readingColumn).fillMaxWidth()
            .heightIn(min = Spacing.controlHeight).padding(horizontal = Spacing.s, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolButton(CLOSE_FULL_SCREEN, onClose, Modifier.size(Spacing.touchTarget)) { LucideIcon(LucideIcons.ChevronDown, colors.text, size = IconSize.large) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            QuranText(surahName, QuranTheme.typography.entry, Modifier.semantics { heading() }, color = colors.text, textAlign = TextAlign.Center)
            QuranText(line, QuranTheme.typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        // As wide as the way out on the other side, so the name stands in the middle.
        Box(Modifier.size(Spacing.touchTarget))
    }
}

@Composable
private fun SurahAlone(surahName: String, reciter: String, veil: Color) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().softVeil(veil).padding(Spacing.l), horizontalAlignment = Alignment.CenterHorizontally) {
            QuranText(surahName, QuranTheme.typography.title, color = QuranTheme.colors.text, textAlign = TextAlign.Center)
            QuranText(reciter, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}
