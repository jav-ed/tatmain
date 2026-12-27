package com.example.quran.feature.player.sheet.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.feature.player.sheet.GlyphButton
import com.example.quran.core.design.components.sheets.SHEET_SIDES
import com.example.quran.core.design.components.sheets.SHEET_TOP
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.player.sheet.PinnedLine
import com.example.quran.feature.player.sheet.PlayerActions

/** What a screen reader says for the way from a page of the player (Go to, Options) back to its face. */
val BACK_TO_PLAYER: String get() = PlayerControlsText.backToPlayer

/**
 * A page that a door of the face opens ("Go to", "Options"): the way back and the name of the page in the serif, then what the page holds, and the pinned line under them so the recitation can still be paused and
 * followed from here. A [low] page is only as tall as what it holds, so the ayah behind the sheet stays in sight. Back (the system's and the arrow) returns to the face; the sheet closes only from the face.
 */
@Composable
internal fun SubPage(title: String, onBack: () -> Unit, state: PlayerState.Playing, surahName: String, actions: PlayerActions, low: Boolean = false, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    Column(if (low) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f, fill = !low).fillMaxWidth()) {
            Column((if (low) Modifier.fillMaxWidth() else Modifier.fillMaxSize()).scrollFade(scroll).verticalScroll(scroll).padding(start = SHEET_SIDES, top = SHEET_TOP, end = SHEET_SIDES, bottom = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    GlyphButton(BACK_TO_PLAYER, onBack) { LucideIcon(LucideIcons.ArrowLeft, QuranTheme.colors.text, size = IconSize.large) }
                    QuranText(title, QuranTheme.typography.title, Modifier.semantics { heading() })
                }
                content()
            }
        }
        PinnedLine(state, surahName, actions)
    }
}
