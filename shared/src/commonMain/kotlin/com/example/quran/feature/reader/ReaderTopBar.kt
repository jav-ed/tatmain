package com.example.quran.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.BackButton
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.AaButton
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isNarrowScreen
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.model.PageNames
import com.example.quran.core.model.SurahInfo

/**
 * The bar above the reader: back, which surah this is, the button to listen and the button that opens the quick view switch (its foot leads to all the settings). The name of the surah, with a small
 * arrow beside it, opens "Go to a surah" (2026-12-11), the sheet for moving to another surah. The button to listen is on the bar only while
 * [showListen], that is while the player holds nothing: with a surah in the player the bar at the foot has the play and the pause (and the banner offers to change over to this surah), and the same button on the
 * other side of the screen would ask the reader which one to use. It comes and goes with a short slide and fade, none with less motion asked for. A toggle for the ayah slider stood here from 2026-11-07 until
 * the owner let it go (2026-12-04): holding the quick scroll's thumb brings that slider, and the player bar slides through the ayat itself. The words of the bar grow at most 1.3 times with the system text: it holds three buttons of a fixed size and the name, and at twice the size the name stood in a column of 60 dp;
 * the text of the reader below it grows in full.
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
    // narrowest phone (63. Al-Munaafiqoon at 320 dp) wraps after the number and never after "Al-".
    val name: @Composable (Modifier) -> Unit = { nameModifier ->
        // The whole block is the way to another surah, so the finger has room; the arrow beside the name says so.
        Column(nameModifier.clip(RoundedCornerShape(NAME_CORNER)).clickable(onClickLabel = PageNames.GO_TO_A_SURAH, role = Role.Button, onClick = onOpenSurahs).padding(horizontal = Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                NameText(
                    "${surah.number}. ${surah.transliteratedName}",
                    typography.entry.copy(fontSize = TITLE_SIZE, lineHeight = TITLE_LINE, textDirection = TextDirection.ContentOrLtr),
                    modifier = Modifier.weight(1f, fill = false),
                )
                LucideIcon(LucideIcons.ChevronDown, colors.accent, size = 20.dp)
            }
            QuranText("${surah.ayahCount} ayat · ${surah.revelationPlace.placeName}", typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
        }
    }
    val actions: @Composable () -> Unit = {
        // Plain tools, with no frame: a ring round each drew the eye to the buttons and away from the name and the text (owner, 2026-11-04). The one that starts the recitation takes the accent, the one that
        // opens the choices of the view is in the ink ("Aa" is the sign for text and view choices that readers know from every reading app). The settings are not on the bar: they are the foot of that sheet, so
        // the bar holds what is used while reading.
        AnimatedVisibility(showListen, enter = expandHorizontally(motionSpec()) + fadeIn(motionSpec()), exit = shrinkHorizontally(motionSpec()) + fadeOut(motionSpec())) {
            IconSymbolButton(LucideIcons.PlayFilled, "Listen to this surah", onListen, tint = colors.accent)
        }
        AaButton(onOpenViewSwitch)
    }
    Column(modifier = modifier.fillMaxWidth().background(colors.veil).statusBarsPadding()) {
        AtMostTextScale(BAR_MAX_TEXT_SCALE) {
            if (isLargeText() || isNarrowScreen()) {
                // The buttons take about 100 dp of a phone (140 dp with the three of an idle player), so at the larger text sizes the name had a column of 60 dp ("Muna" over "afiqoon"): it gets a line of its own under them.
                // The same on a phone narrower than 360 dp, where the name of 63. Al-Munaafiqoon had 112 dp beside the three tools and broke inside the word ("Al-Munaa" over "fiqoon").
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onClick = onBack)
                    Spacer(Modifier.weight(1f))
                    actions()
                }
                name(Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s))
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onClick = onBack)
                    name(Modifier.weight(1f).padding(horizontal = Spacing.s))
                    actions()
                }
            }
            HairlineDivider()
        }
    }
}

private const val BAR_MAX_TEXT_SCALE = 1.3f
private val NAME_CORNER = 10.dp
private val TITLE_SIZE = 20.sp
private val TITLE_LINE = 24.sp
