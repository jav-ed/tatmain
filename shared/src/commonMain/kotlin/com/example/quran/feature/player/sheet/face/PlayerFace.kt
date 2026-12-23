package com.example.quran.feature.player.sheet.face

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.FAULT_REPORTED
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.sheets.SHEET_SIDES
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.marks.LanguageMark
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.player.sheet.PinnedLine
import com.example.quran.feature.player.sheet.PlayerActions
import com.example.quran.feature.player.sheet.PlayerPage
import com.example.quran.feature.player.sheet.pages.heard.HeardChoice
import com.example.quran.feature.player.sheet.pages.heard.WHAT_YOU_HEAR
import com.example.quran.feature.player.sheet.pages.heard.inWords
import kotlin.math.roundToInt

/**
 * The face of the player sheet (feature A1), one page and no tabs: the hour's band with the name of the surah, where the recitation is and the way down; the reciter's face on the band's rule beside the name; the seek
 * bar and the transport; the two doors ([Doors]); then the ayah that is recited, whole, with its translations, and the one after it ([AyahView], drawn by [ayahLens] because the words of the Quran are drawn by the reader's
 * own pieces). All of it is one scroll. Once the controls have scrolled out of sight one line stays at the foot ([PinnedLine]), and while the listener reads below the controls the view follows the recitation: the next
 * ayah comes to the top. At the top the view does not move, the ayah fades over in its place. A recitation that plays a whole surah without marks has no ayah to show or to step by: its body is [WholeSurahPage] and its
 * transport moves by time when the engine knows the length.
 */
@Composable
internal fun PlayerFace(
    state: PlayerState.Playing,
    surahName: String,
    reciterMark: @Composable (Reciter, Dp) -> Unit,
    ayahLens: AyahLens?,
    actions: PlayerActions,
    scene: SceneView?,
    /** What the listener chose to hear, or null where the platform cannot play a translation. */
    heard: HeardChoice?,
    scroll: ScrollState,
    onOpenPage: (PlayerPage) -> Unit,
) {
    // The ayah the finger is at while it drags the seek bar: the line under the name and the view show it at once, before the recitation goes there. Null while no finger is on the bar.
    var scrubbed by remember { mutableStateOf<Int?>(null) }
    // Where the controls end in the scroll, in pixels: the pinned line comes when the pause is about half out of sight.
    var controlsEnd by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val outOfSight = with(LocalDensity.current) { PAUSE_OUT.roundToPx() }
    val pinned by remember { derivedStateOf { scroll.value > controlsEnd - outOfSight } }
    // Where the ayah that is recited stands in the scroll: the view's own top and the ayah's top inside the view.
    var viewTop by remember { mutableIntStateOf(0) }
    var nowTop by remember { mutableIntStateOf(0) }
    // At once and not glided: the view fades over to the new ayah, and a glide under that would move the old one while it goes. Only a listener who reads below the controls is carried along; one at the top stays put.
    LaunchedEffect(state.ayah.ayah, viewTop, nowTop) { if (state.following && pinned) scroll.scrollTo(viewTop + nowTop) }

    val compact = state.following && ayahLens == null
    Column(if (compact) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f, fill = !compact).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().scrollFade(scroll).verticalScroll(scroll)) {
                Column(Modifier.onSizeChanged { controlsEnd = it.height }) {
                    PlayerHead(headVoice(state, heard, reciterMark, actions, onOpenPage), surahName, headline(state, scrubbed), actions.onClose, actions.onFullScreen, scene)
                    val note = state.said ?: FAULT_REPORTED.takeIf { state.reciter.faultReported(state.ayah.surah) }
                    if (note != null) NoteLine(note)
                    Transport(state, { scrubbed = it }, actions, Modifier.padding(horizontal = SHEET_SIDES))
                }
                Doors({ onOpenPage(PlayerPage.GoTo) }, { onOpenPage(PlayerPage.Options) }, Modifier.padding(horizontal = SHEET_SIDES).padding(top = Spacing.l, bottom = if (compact) Spacing.l else 0.dp))
                if (state.following && ayahLens != null) {
                    Column(Modifier.padding(horizontal = SHEET_SIDES).padding(top = Spacing.s, bottom = Spacing.l).onGloballyPositioned { viewTop = it.positionInParent().y.roundToInt() }) {
                        AyahView(state, scrubbed ?: state.ayah.ayah, scrubbing = scrubbed != null, lens = ayahLens, onNow = { top, _ -> nowTop = top }, onOpenReader = actions.onShowInReader)
                    }
                } else if (!state.following) {
                    Column(Modifier.padding(horizontal = SHEET_SIDES).padding(top = Spacing.m, bottom = Spacing.l)) { WholeSurahPage(actions) }
                }
            }
        }
        val rise = motionSpec<Float>()
        AnimatedVisibility(pinned, enter = fadeIn(rise) + expandVertically(motionSpec<IntSize>()), exit = fadeOut(rise) + shrinkVertically(motionSpec<IntSize>())) { PinnedLine(state, surahName, actions) }
    }
}

// Whose voice the head shows. Where only a translation is heard nobody recites, so its reader stands there with the letters of the language, and a touch leads to the languages.
private fun headVoice(state: PlayerState.Playing, heard: HeardChoice?, reciterMark: @Composable (Reciter, Dp) -> Unit, actions: PlayerActions, open: (PlayerPage) -> Unit): HeadVoice {
    val openHeard = { open(PlayerPage.Heard) }
    val reader = state.heard.aloneVoice
    return if (reader == null) HeadVoice(state.reciter.name, CHANGE_RECITER, actions.onOpenReciters, heard?.inWords(), openHeard) { reciterMark(state.reciter, it) }
    else HeadVoice(reader.title, WHAT_YOU_HEAR, openHeard, heard?.inWords(), openHeard) { LanguageMark(reader.sign, it) }
}

// A note at playback on its own line, so the name above it stays as calm as on every other surah: the one QUD's yes asks for (a reported fault), or why a surah plays whole although it should follow along.
@Composable
private fun NoteLine(text: String) {
    val colors = QuranTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = SHEET_SIDES).padding(top = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        LucideIcon(LucideIcons.CircleAlert, colors.textSecondary, Modifier.padding(top = 1.dp), size = IconSize.small)
        NoWidowText(text, QuranTheme.typography.caption, Modifier.weight(1f), color = colors.textSecondary)
    }
}

// The pinned line comes when the lower 64 dp of the controls, the pause, has left the view.
private val PAUSE_OUT = 64.dp
