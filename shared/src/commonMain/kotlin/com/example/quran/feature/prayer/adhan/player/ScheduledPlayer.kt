package com.example.quran.feature.prayer.adhan.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.feature.prayer.adhan.AdhanScreen
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.feature.prayer.adhan.AdhanWords
import com.example.quran.feature.prayer.adhan.player.controls.PlayerDock
import com.example.quran.core.design.motion.rememberPlayerVisibility

/** The same scheduled player inside Tatmain and over the keyguard. Only the in-app host offers replay. */
@Composable
internal fun ScheduledPlayer(
    scene: AdhanScene, prayer: Prayer?, timeText: String?, voice: AdhanVoice?, shown: AdhanShown?, calling: Boolean,
    position: () -> Int, stop: () -> Unit, replay: (() -> Unit)? = null, hide: (() -> Unit)? = null,
) {
    var options by remember { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(true) }
    var meaning by rememberSaveable { mutableStateOf(scene.look.showMeaning) }
    val controls = key(calling) { rememberPlayerVisibility(!calling || options, startQuiet = calling) }
    val quiet = controls.quiet && calling
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = options,
        onBackCompleted = { options = false })
    val withFlag = scene.look.sceneOf(scene.home, readyPlaces()).picture.place?.aqsa == true
    val taps = if (!calling) controls.observe else Modifier.pointerInput(controls, quiet, options) {
        detectTapGestures {
            if (quiet || options) controls.reveal() else controls.quiet = true
            options = false
        }
    }
    AdhanStage(scene, quiet, running = calling && moving, modifier = taps) {
        AdhanScreen(prayer, timeText, shown, meaning, scene.look.effects, calling,
            voice = voice, position = position(), onStop = stop, quiet = quiet, withFlag = withFlag,
            onReplay = replay?.let { play -> { options = false; play() } })
        if (quiet || options) Box(Modifier.fillMaxSize().semantics {
            contentDescription = if (quiet) PrayerAdhanPlayerText.showControls else PrayerAdhanPlayerText.closeOptions
            if (calling) customActions = listOf(CustomAccessibilityAction(AdhanWords.STOP) { stop(); true })
        }.clickable(role = Role.Button, indication = null, interactionSource = null) { controls.reveal(); options = false })
        if (hide != null && !quiet && !options) {
            SymbolButton(PrayerAdhanPlayerText.hide, hide, Modifier.align(Alignment.TopStart).safeDrawingPadding()
                .padding(top = Spacing.s, start = Spacing.l).size(Spacing.touchTarget)) {
                LucideIcon(LucideIcons.ChevronDown, Dusk.ink, size = IconSize.action)
            }
        }
        PlayerDock(options, { options = !options; controls.reveal() },
            Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = Spacing.s, end = Spacing.l)) {
            SymbolButton(if (meaning) PrayerAdhanPlayerText.hideMeaning else PrayerAdhanPlayerText.showMeaning, { meaning = !meaning },
                Modifier.size(Spacing.touchTarget)) {
                LucideIcon(LucideIcons.Languages, if (meaning) Dusk.gold else Dusk.ink, size = IconSize.action)
            }
            SymbolButton(if (moving) PrayerAdhanPlayerText.still else PrayerAdhanPlayerText.animate, { moving = !moving },
                Modifier.size(Spacing.touchTarget)) {
                LucideIcon(LucideIcons.Image, if (moving) Dusk.gold else Dusk.ink, size = IconSize.action)
            }
        }
    }
}
