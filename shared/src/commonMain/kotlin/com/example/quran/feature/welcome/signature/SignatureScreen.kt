package com.example.quran.feature.welcome.signature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.selection.ChoiceStrip
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.model.Quran

/** Selecting a scene saves it. Replaying only restarts its clock. */
@Composable
internal fun SignatureScreen(
    scene: WelcomeScene,
    quran: Quran,
    onChoose: (WelcomeScene) -> Unit,
    onBack: () -> Unit,
) {
    val colors = QuranTheme.colors
    val reduced = LocalSystemReducesMotion.current
    val scroll = rememberScrollState()
    var replay by remember { mutableIntStateOf(0) }
    LaunchedEffect(scene, replay) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically) {
            IconSymbolButton(LucideIcons.ArrowLeft, SharedPagesText.back, onBack, Modifier.size(Spacing.touchTarget))
            QuranText(SharedPagesText.theName, QuranTheme.typography.barTitle, Modifier.weight(1f).semantics { heading() })
            if (!reduced) IconSymbolButton(LucideIcons.RefreshCw, WelcomeText.replayWelcome, { replay++ }, Modifier.size(Spacing.touchTarget))
        }
        Box(Modifier.fillMaxWidth().weight(1f).background(scene.base).verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
            SignaturePanel(scene, quran, Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth(), replay = replay)
        }
        ChoiceStrip(WelcomeScene.entries.map { it.label }, scene.ordinal,
            { index -> onChoose(WelcomeScene.entries[index]) }, Modifier.widthIn(max = Spacing.readingColumn).padding(horizontal = Spacing.m, vertical = Spacing.xs))
    }
}
