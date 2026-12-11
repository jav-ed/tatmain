package com.example.quran.feature.player.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.design.scene.window.SceneWindow
import com.example.quran.core.design.theme.QuranTheme

/**
 * The first page of the sheet for a recording that plays the surah whole and cannot say which ayah it is at: a surah in one file whose times are missing or do not fit the recording. The app never guesses where an ayah
 * begins, so there is no ayah to show, and the page says so in plain words. It is no dead end: it gives the two ways on, to the reader, where the listener follows the ayat by
 * eye while the recitation goes on, and to the reciters, where a voice recorded ayah by ayah can be followed. The foot still plays and pauses.
 * Why such a surah has no times, and how many do not: Project_Manag/Docs/Assets/Reciters/known_Issues.md ("A surah that plays whole"). It is never because the surah is not downloaded.
 */
@Composable
internal fun WholeSurahPage(actions: PlayerActions, scene: SceneView?) {
    val typography = QuranTheme.typography
    // The words are English and read left to right in any layout, as the rows of the sheet do; the heading fills the width like the sentence under it, so both begin at the same edge when the layout is mirrored.
    val ltr = TextDirection.ContentOrLtr
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        // The page has room and no ayah to show, so it opens a window onto the hour of the home's picture above its words (owner, 2026-12-05).
        if (scene != null) SceneWindow(scene, Modifier.padding(bottom = Spacing.s))
        QuranText("No ayah is shown for this recording", typography.entry.copy(textDirection = ltr), modifier = Modifier.fillMaxWidth().semantics { heading() })
        // The names of the reciter and of the surah are on the sheet above (the face and the title), so the sentence is short: a listener who glances reads the why in two breaths.
        NoWidowText("The app does not know where each ayah begins in it, and it never guesses.", typography.body.copy(textDirection = ltr), color = QuranTheme.colors.textSecondary)
        RowGroup(null) {
            // The same name as the deep card of the page "Go to": one verb for one way, back where it plays (here the first ayah, as nothing says where it is). The mark has the width of the icon of the row below,
            // so the two names start at the same place.
            row { MenuRow("Show in the reader", "Read the surah while it plays", actions.onShowInReader, mark = { Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) { QuranMark() } }) }
            // A voice recorded ayah by ayah is "Ayah by ayah" on the page of the reciters, and its ayah is always marked as it is heard.
            row { MenuRow("Choose another reciter", "Ayah by ayah voices can be followed", actions.onOpenReciters, icon = LucideIcons.MicVocal) }
        }
    }
}
