package com.example.quran.feature.welcome

import com.example.quran.core.language.words.WelcomeText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.theme.QuranIndication
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.model.Quran
import com.example.quran.feature.welcome.signature.SignaturePanel

/** The illustration may finish in its own time. Both ways out stay in reach from frame one. */
@Composable
internal fun WelcomeIntroduction(scene: WelcomeScene, quran: Quran?, onContinue: () -> Unit, onSkip: () -> Unit) {
    SystemBarsFor(isDark = scene.base.luminance() < scene.ink.luminance())
    Column(Modifier.fillMaxSize().background(scene.base).safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = Spacing.readingColumn).fillMaxWidth()) {
            SignaturePanel(scene, quran, Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight))
        }
        Row(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(start = Spacing.s, end = Spacing.pageSide, top = Spacing.s, bottom = Spacing.l),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkipButton(onSkip, scene.secondary)
            Row(
                Modifier.weight(1f, fill = false).heightIn(min = Spacing.touchTarget).clip(ControlStyle.standard)
                    .background(scene.accent)
                    .clickable(interactionSource = null, indication = QuranIndication(scene.base), role = Role.Button, onClick = onContinue)
                    .padding(horizontal = Spacing.xl, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                QuranText(WelcomeText.continueOn, QuranTheme.typography.compactEntry, Modifier.weight(1f, fill = false), color = scene.base)
                LucideIcon(LucideIcons.ArrowRight, scene.base, size = IconSize.regular)
            }
        }
    }
}
