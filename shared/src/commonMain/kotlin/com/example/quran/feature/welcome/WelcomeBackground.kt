package com.example.quran.feature.welcome

import androidx.compose.runtime.Composable
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.choice.gallery.PackPreview
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.gallery.BackgroundTile
import com.example.quran.core.design.scene.choice.gallery.rememberBackgroundSelection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.WELCOME_PICTURES

/**
 * The background, asked with the picture itself (owner, 2026-12-27: a new reader was left with a plain page and never met the pictures). The chosen one fills the screen as it will on the home,
 * and one switch brings it behind the reading too. A tap chooses at once, also before the picture is here: until then its small preview from the app stands in.
 */
@Composable
internal fun WelcomeBackground(
    chosen: ScenePicture,
    behindReading: Boolean,
    downloads: DownloadCenter,
    sky: SkyNow,
    onChoose: (ScenePicture) -> Unit,
    onBehindReading: (Boolean) -> Unit,
    onOpenAll: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val selection = rememberBackgroundSelection(downloads, chosen, chooseAtOnce = true, onChoose)
    val colors = QuranTheme.colors
    SystemBarsFor(isDark = true, navigationIsDark = colors.background.luminance() < .5f)
    BoxWithConstraints(Modifier.fillMaxSize().background(Dusk.lake)) {
        // What a picture is about lies around its middle, where the panel would cover it, so the picture stands higher here. The panel covers the strip this leaves at the foot.
        Box(Modifier.fillMaxSize().offset(y = -maxHeight * PICTURE_LIFT)) { ChosenPicture(chosen, selection.ready.has(chosen), sky) }
        // The title stands on the sky of every picture, light ones too.
        Box(Modifier.fillMaxWidth().height(maxHeight * SHADE_HEIGHT).background(Brush.verticalGradient(listOf(Dusk.lake.copy(alpha = .72f), Dusk.lake.copy(alpha = 0f)))))
        val panelHeight = maxHeight * PANEL_HEIGHT
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).widthIn(max = Spacing.readingColumn).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconSymbolButton(LucideIcons.ArrowLeft, SharedPagesText.back, onBack, Modifier.size(Spacing.touchTarget), tint = Dusk.ink)
                    SkipButton(onSkip, Dusk.ink)
                }
                QuranText(WelcomeText.chooseBackground, QuranTheme.typography.title, Modifier.padding(horizontal = Spacing.pageSide).semantics { heading() }, color = Dusk.ink)
            }
            // Large text or a short phone scrolls inside the panel, so the picture above it and Continue under it both stay.
            Column(
                Modifier.heightIn(max = panelHeight).fillMaxWidth().clip(PANEL_SHAPE).background(colors.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.weight(1f, fill = false).widthIn(max = Spacing.readingColumn).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.pageSide).padding(top = Spacing.m, bottom = Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    val state = chosen.packId?.let(selection.states::get)
                    val size = chosen.packId?.takeIf { state != null }?.let { formatBytes(downloads.pack(it).bytes) }
                    val words = backgroundWords(chosen, if (selection.ready.has(chosen)) PackState.Ready else state, size)
                    val viewAll = @Composable { TextButton(LookScenesText.viewAll, onOpenAll, Modifier.heightIn(min = Spacing.touchTarget)) }
                    if (isLargeText()) {
                        QuranText(words, QuranTheme.typography.caption, color = colors.textSecondary)
                    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        QuranText(words, QuranTheme.typography.caption, Modifier.weight(1f), color = colors.textSecondary)
                        viewAll()
                    }
                    WELCOME_PICTURES.chunked(if (isLargeText()) 2 else WELCOME_PICTURES.size).forEach { pictures ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            pictures.forEach { BackgroundTile(it, selection, sky, Modifier.weight(1f), TILE_RATIO) }
                        }
                    }
                    if (isLargeText()) viewAll()
                    SwitchRow(WelcomeText.behindReading, behindReading, onBehindReading, description = WelcomeText.behindReadingLine)
                }
                Box(Modifier.widthIn(max = Spacing.readingColumn)) { StartBar(WelcomeText.continueOn, onContinue) }
            }
        }
    }
}

@Composable
private fun ChosenPicture(chosen: ScenePicture, ready: Boolean, sky: SkyNow) {
    val still = LocalSystemReducesMotion.current
    Crossfade(chosen to ready, animationSpec = motionSpec(), label = "Chosen background") { (picture, here) ->
        val pack = picture.packId
        if (here || pack == null) {
            val scene = remember(picture) { HomeSettings().withPicture(picture).scene }
            SceneBackdrop(scene, shownSky(scene, sky.moment), sky.moon, animate = !still)
        } else PackPreview(pack)
    }
}

/** What the page says about the chosen background. [state] is null for a website background whose list is not here yet, [size] the size of its download. */
internal fun backgroundWords(picture: ScenePicture, state: PackState?, size: String?): String = when (state) {
    PackState.Ready -> WelcomeText.pictureHere(picture.label)
    PackState.Waiting, is PackState.Working -> WelcomeText.pictureComing(picture.label, known(size, picture))
    PackState.WaitingForWifi -> WelcomeText.pictureWifi(picture.label, known(size, picture))
    PackState.NotYet, is PackState.Paused, is PackState.Failed -> WelcomeText.pictureTap(picture.label, known(size, picture))
    null -> WelcomeText.pictureNotYet(picture.label)
}

private fun known(size: String?, picture: ScenePicture): String = checkNotNull(size) { "The background $picture has a download but no size was given for it" }

private const val TILE_RATIO = .82f
private const val SHADE_HEIGHT = .3f
private const val PICTURE_LIFT = .2f
private const val PANEL_HEIGHT = .74f
private val PANEL_SHAPE = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
