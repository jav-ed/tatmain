package com.example.quran.feature.reader

import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.buttons.BackButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.AaButton
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.SYMBOL_BUTTON_SIZE
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SurahInfo

/**
 * The chrome above the reader (owner, 2026-12-11): three small capsules that float on the page's veil, not a bar: the way back, the name of the surah with its two lines, and the buttons to listen and to
 * open the quick view switch (its foot leads to all the settings). The page starts below them, so no ayah ever stands under them at rest; while the reader reads forward they step away altogether, see
 * [com.example.quran.feature.reader.aids.rememberTopBarShown]. The name of the surah, with a small arrow beside it, opens "Go to a surah" (2026-12-11), the sheet for moving to another surah. The button to
 * listen is in its capsule only while [showListen], that is while the player holds nothing: with a surah in the player the bar at the foot has the play and the pause (and the banner offers to change over
 * to this surah), and the same button on the other side of the screen would ask the reader which one to use. It comes and goes with a short slide and fade, none with less motion asked for. A toggle
 * for the ayah slider stood here from 2026-11-07 until the owner let it go (2026-12-04): holding the quick scroll's thumb brings that slider, and the player bar slides through the ayat itself. The words
 * of the capsules grow at most 1.3 times with the system text, and the name capsule grows in height with its lines, so at twice the size the three still stand in one row (64 dp, not the 107 dp the bar took);
 * the text of the reader below grows in full.
 */
@Composable
fun ReaderTopBar(
    surah: SurahInfo,
    showListen: Boolean,
    onBack: () -> Unit,
    onListen: () -> Unit,
    onOpenViewSwitch: () -> Unit,
    onOpenSurahs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // The name of the surah is a name, so it is in the serif of the app like the titles of every other page, a little smaller to leave the text its room. It is a NameText so that a long one on the
    // narrowest phone (63. Al-Munaafiqoon at 320 dp) wraps after the number and never after "Al-"; the capsule is as tall as its lines need.
    val name: @Composable (Modifier) -> Unit = { nameModifier ->
        // The whole capsule is the way to another surah, so the finger has room; the arrow beside the name says so.
        Column(
            nameModifier.heightIn(min = SYMBOL_BUTTON_SIZE).floating(RoundedCornerShape(NAME_CORNER)).clickable(onClickLabel = SharedPagesText.goToASurah, role = Role.Button, onClick = onOpenSurahs)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                NameText(
                    "${surah.number}. ${surah.transliteratedName}",
                    typography.barTitle,
                    modifier = Modifier.weight(1f, fill = false),
                )
                LucideIcon(LucideIcons.ChevronDown, colors.accent, size = IconSize.regular)
            }
            QuranText(SharedPlacesText.ayatCount(surah.ayahCount) + " · " + surah.revelationPlace.placeName, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
        }
    }
    // Plain tools in their own capsule. The one that starts the recitation takes the accent, the one that opens the choices of the view is in the ink ("Aa" is the sign for text and view choices that
    // readers know from every reading app). The settings are not here: they are the foot of that sheet, so the capsules hold what is used while reading.
    val actions: @Composable () -> Unit = {
        AnimatedVisibility(showListen, enter = expandHorizontally(motionSpec()) + fadeIn(motionSpec()), exit = shrinkHorizontally(motionSpec()) + fadeOut(motionSpec())) {
            IconSymbolButton(LucideIcons.PlayFilled, ReaderPageText.listenToSurah, onListen, tint = colors.accent)
        }
        AaButton(onOpenViewSwitch)
    }
    // The veil stays under the capsules, so the page's picture (if the reader chose one) is calm behind them as it was behind the bar.
    Column(modifier = modifier.fillMaxWidth().background(colors.veil)) {
        AtMostTextScale(BAR_MAX_TEXT_SCALE) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(Modifier.floating(CircleShape)) { BackButton(onClick = onBack, modifier = Modifier.clip(CircleShape)) }
                name(Modifier.weight(1f))
                Row(Modifier.floating(CircleShape), verticalAlignment = Alignment.CenterVertically) { actions() }
            }
        }
    }
}

private const val BAR_MAX_TEXT_SCALE = 1.3f
private val NAME_CORNER = 22.dp

// The capsules lift a little off the page, as on the approved board: a soft shadow, then the paper of the app cut to the capsule.
@Composable
private fun Modifier.floating(shape: Shape): Modifier =
    shadow(CAPSULE_LIFT, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.18f)).paper(shape)

private val CAPSULE_LIFT = 6.dp
