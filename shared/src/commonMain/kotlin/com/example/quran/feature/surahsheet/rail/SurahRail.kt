package com.example.quran.feature.surahsheet.rail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.SurahInfo
import com.example.quran.feature.surahsheet.SurahDoor

/**
 * The rail of all the surahs (2026-12-11): the surah that is shown stands on a hairline on which the surahs revealed in Madinah are small gold stretches ([RailTrack]). A finger on it raises the dark
 * lens with the surah under it ([SurahLens]) and going up steers finer, as on every seek bar; the round buttons on both sides go one surah at a time. While another surah than the one the reader is in is
 * shown, a small ring keeps this one's place, and under the rail one button goes to the shown surah and a quiet one stays. A finger or a button only shows a surah: nothing opens or plays before the button.
 */
@Composable
internal fun SurahRail(metadata: QuranMetadata, current: Int, door: SurahDoor, onChoose: (SurahInfo) -> Unit) {
    // The surah the rail stands at: this one until a finger or a round button shows another.
    var shown by rememberSaveable(current) { mutableIntStateOf(current) }
    val scrub = remember { ScrubState() }
    val count = metadata.surahs.size
    // A scale of numbers reads from 1 to 114 left to right, as the English words around it do.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth().padding(top = Spacing.m, bottom = Spacing.xs)) {
            Legend(metadata)
            Box {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    Stepper(LucideIcons.ChevronLeft, SurahsListText.before, enabled = shown > 1) { shown -= 1 }
                    RailTrack(metadata, current, shown, scrub, onShow = { shown = it }, Modifier.weight(1f))
                    Stepper(LucideIcons.ChevronRight, SurahsListText.after, enabled = shown < count) { shown += 1 }
                }
                SurahLens(scrub, metadata, trackInset = Spacing.compactTarget + GAP)
            }
            // The buttons always take their room, shown or not: the sheet is as tall before a choice as after it, so a round button never moves away from under a finger that taps it again. Until a surah
            // is shown that room holds the ends of the scale and says what the rail is for.
            val chosen = shown != current
            Box {
                Choice(chosen, metadata.surah(shown), metadata.surah(current), door, onChoose, onStay = { shown = current })
                if (!chosen) Rest(count, invite = !scrub.holding, Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun Legend(metadata: QuranMetadata) {
    val count = metadata.surahs.count { it.revelationPlace == RevelationPlace.Medinan }
    val caption = QuranTheme.typography.caption
    // The mark stands in the middle of the first line, also where large text makes the words wrap to a second one.
    val line = with(LocalDensity.current) { caption.lineHeight.toDp() }
    Row(Modifier.padding(start = Spacing.compactTarget + GAP), horizontalArrangement = Arrangement.spacedBy(Spacing.xs + Spacing.xxs)) {
        Box(Modifier.height(line), contentAlignment = Alignment.Center) {
            Box(Modifier.size(12.dp, 4.dp).clip(RoundedCornerShape(1.dp)).background(QuranTheme.colors.ornament))
        }
        QuranText(SurahsListText.revealedInCount(RevelationPlace.Medinan.placeName, count, metadata.surahs.size), caption, color = QuranTheme.colors.textSecondary)
    }
}

@Composable
private fun Stepper(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(
        Modifier.size(Spacing.compactTarget).clip(CircleShape).border(HAIRLINE, colors.divider, CircleShape)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, if (enabled) colors.accent else colors.disabled) }
}

// Under the rail before a surah is chosen: the ends of the scale and, in the room kept for the buttons, a quiet word that teaches the rail. The word goes while a finger is on it.
@Composable
private fun Rest(count: Int, invite: Boolean, modifier: Modifier) {
    Column(modifier) {
        Ends(count)
        if (invite) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.compactTarget + GAP), contentAlignment = Alignment.Center) {
                QuranText(SurahsListText.slideToSee, QuranTheme.typography.caption.copy(textAlign = TextAlign.Center), color = QuranTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun Ends(count: Int) {
    val style = QuranTheme.typography.smallCaption
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.compactTarget + GAP)) {
        QuranText("1", style, color = QuranTheme.colors.textSecondary)
        Spacer(Modifier.weight(1f))
        QuranText("$count", style, color = QuranTheme.colors.textSecondary)
    }
}

// Unseen and not to be touched while the rail stands at this surah: it only holds the room.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choice(visible: Boolean, surah: SurahInfo, current: SurahInfo, door: SurahDoor, onChoose: (SurahInfo) -> Unit, onStay: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(start = Spacing.compactTarget + GAP, top = Spacing.xs)
            .alpha(if (visible) 1f else 0f)
            .then(if (visible) Modifier else Modifier.clearAndSetSemantics {}),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryButton(door.verb(surah), { if (visible) onChoose(surah) }, icon = LucideIcons.PlayFilled.takeIf { door == SurahDoor.Player })
        TextButton(SurahsListText.stayOn(current.transliteratedName), { if (visible) onStay() })
    }
}

private val GAP = 10.dp
