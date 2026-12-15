package com.example.quran.feature.home.settings.picture

import com.example.quran.core.design.components.controls.selection.ActionChip
import com.example.quran.feature.home.HomeWords
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.SceneLook
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.scene.choice.PreviewClock
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.theme.LocalBarLift
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.SceneMovement

/** Render the selected layers without Home's text or its veils. Pause and hidden controls stay local. */
@Composable
internal fun ScenePreview(settings: HomeSettings, sky: SkyNow, hour: HourTry?,
    onChangeBackground: (() -> Unit)? = null, close: () -> Unit) {
    var controls by rememberSaveable { mutableStateOf(true) }
    var paused by rememberSaveable { mutableStateOf(false) }
    val colors = QuranTheme.colors
    val scene = settings.sceneShown(LocalSystemReducesMotion.current)
    val moment = remember(scene, sky) { shownSky(scene, sky.moment) }
    val background = if (scene.picture.usesTheme) colors.background else moment.tone.top
    val dark = background.luminance() < .18f
    SystemBarsFor(dark)
    val look = SceneLook(colors.text, colors.textSecondary, background, dark, veil = null)
    val surface = colors.background.copy(alpha = .94f)
    Box(Modifier.fillMaxSize().background(background).semantics { paneTitle = scene.picture.label }) {
        PreviewGestures(scene.picture, paused, controls, { controls = !controls }) { camera ->
            SceneBackdrop(scene, moment, sky.moon, look, wordsBottom = 0f, animate = !paused, preservePhase = true, camera = camera)
        }
        if (controls) {
            val barLift by LocalBarLift.current
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = barLift).padding(Spacing.m)) {
                val button = Modifier.size(Spacing.touchTarget).background(surface, CircleShape)
                IconSymbolButton(LucideIcons.X, "Close preview", close, button.align(Alignment.TopStart), tint = colors.text)
                if (onChangeBackground != null) {
                    ActionChip(HomeWords.CHANGE_BACKGROUND, onChangeBackground,
                        Modifier.align(Alignment.TopCenter).padding(horizontal = Spacing.touchTarget + Spacing.s))
                }
                if (scene.picture.followsLight && scene.movement != SceneMovement.None) {
                    IconSymbolButton(
                        if (paused) LucideIcons.PlayFilled else LucideIcons.PauseFilled,
                        if (paused) "Resume preview" else "Pause preview",
                        { paused = !paused }, button.align(Alignment.TopEnd), tint = colors.text,
                    )
                }
                if (hour != null) {
                    Column(Modifier.align(Alignment.BottomCenter).widthIn(max = Spacing.readingColumn)
                        .fillMaxWidth().background(surface, RoundedCornerShape(Spacing.xl)).padding(top = Spacing.s)) {
                        PreviewClock(hour)
                    }
                }
            }
        }
    }
}
