package com.example.quran.feature.prayer.adhan

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/**
 * What the adhan screen stands on, handed in by the app because the features never import each other: the drawn scene of the hour ([draw]) and the inks chosen for it, [ink] for the words and
 * [inkQuiet] for the small lines, with [veil] the color that lifts them where the picture alone cannot (null on the theme's paper, which needs none).
 */
class AdhanScenery(val ink: Color, val inkQuiet: Color, val veil: Color?, val draw: @Composable () -> Unit)

/**
 * The screen of the call to prayer (owner, 2026-12-03): the name of the prayer and its time over a drawn scene of the hour, the phrase being called in the middle (the Arabic, our transliteration
 * under it and, where the reader asked for it, our meaning), and one button at the foot. The muezzin's head of the first drafts is gone (the owner found it ugly): the words take its place. While
 * the call sounds ([calling]) the button is Stop, as on the notice; once it has ended it says so and the button closes the screen. [shown] is null while the words of the adhan are not imported
 * yet, and the middle is then left to the scene. [timeText] is null only on the settings page of a reader without prayer times. The [effects] the reader chose are drawn over the scene; none moves where animations are removed.
 */
@Composable
fun AdhanScreen(
    prayer: Prayer,
    timeText: String?,
    shown: AdhanShown?,
    showMeaning: Boolean,
    effects: Set<AdhanEffect>,
    calling: Boolean,
    scenery: AdhanScenery,
    onStop: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /**
     * How far up from the foot of the window something covers the screen: the card of the choices on the settings page. The words keep above it, so the reader sees each choice in them, while the
     * button may stand under the card (the button of a preview does nothing).
     */
    footRoom: Dp = 0.dp,
    recording: String? = null,
) {
    val typography = QuranTheme.typography
    val moving = !LocalSystemReducesMotion.current
    // Where the light of the call goes out from: the middle of the words, or, before any words are drawn, the middle of their room between the time and the button.
    var wordsCenter by remember { mutableStateOf<Offset?>(null) }
    var roomCenter by remember { mutableStateOf<Offset?>(null) }
    // The height of the button with the air under it, from the window's foot: the part of [footRoom] the button already fills.
    var buttonArea by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val safeFoot = with(density) { WindowInsets.safeDrawing.getBottom(this).toDp() }
    Box(modifier.fillMaxSize()) {
        scenery.draw()
        if (AdhanEffect.LightFromTheCall in effects && calling) LightFromTheCall(wordsCenter ?: roomCenter, scenery.ink, moving)
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(TOP_AIR))
            QuranText(AdhanWords.CALL, typography.caption, color = scenery.inkQuiet, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.l))
            QuranText(PrayerNames.title(prayer), typography.display, color = scenery.ink, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(Spacing.xs))
            timeText?.let { QuranText(it, typography.body, color = scenery.inkQuiet, textAlign = TextAlign.Center) }
            val wordsLift = (footRoom - safeFoot - buttonArea).coerceAtLeast(0.dp)
            // The words stand high in the room, in the sky under the time, so the land of the scene and the path of the sun and the moon lie under them (AdhanScenes lowers the land to match).
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = wordsLift).onGloballyPositioned { roomCenter = it.boundsInRoot().center }, contentAlignment = WORDS_PLACE) {
                val words = Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().onGloballyPositioned { if (it.size.height > 0) wordsCenter = it.boundsInRoot().center }
                when {
                    !calling -> QuranText(AdhanWords.ENDED, typography.title.copy(fontStyle = FontStyle.Italic), color = scenery.ink, textAlign = TextAlign.Center, modifier = words)
                    shown is AdhanShown.Calling -> PhraseCalled(shown, showMeaning, scenery, words)
                    shown is AdhanShown.Whole -> WholeAdhan(shown.lines, showMeaning, scenery, words)
                    recording != null -> QuranText(recording, typography.entry, color = scenery.ink, textAlign = TextAlign.Center, modifier = words)
                    else -> Spacer(words)
                }
            }
            if (onStop != null) Column(Modifier.onSizeChanged { buttonArea = with(density) { it.height.toDp() } }) {
                StopButton(calling, scenery.ink, onStop)
                Spacer(Modifier.height(Spacing.xl))
            }
        }
    }
}

// The one control of a call at its time, as on the notice: Stop. After the call it closes the screen. A thin ring in the ink, as the pill of the home, so the picture shows through.
@Composable
private fun StopButton(calling: Boolean, ink: Color, onClick: () -> Unit) {
    val ring = RoundedCornerShape(BUTTON_RADIUS)
    Row(
        Modifier.clip(ring).border(HAIRLINE, ink.copy(alpha = RING_ALPHA), ring).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.xl, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (calling) LucideIcon(LucideIcons.Square, tint = ink, size = IconSize.small)
        QuranText(if (calling) AdhanWords.STOP else AdhanWords.CLOSE, QuranTheme.typography.body, color = ink)
    }
}

// Where the words stand in the room between the time and the button: high, a tenth of the way down.
private val WORDS_PLACE = BiasAlignment(0f, -0.8f)

// Room over the small line at the top, as the date of the home has.
private val TOP_AIR = 40.dp
private val BUTTON_RADIUS = 28.dp
private const val RING_ALPHA = 0.55f
