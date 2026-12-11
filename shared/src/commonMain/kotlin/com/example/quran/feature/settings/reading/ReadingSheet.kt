package com.example.quran.feature.settings.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.controls.UnderlineTabs
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.feature.settings.reading.controls.TopicControls

/**
 * What each tab of the sheet holds: one kind of choice, made of the topics of the settings that belong together, in the order a reader reaches for them. "Text" is how the words are set (size, spacing, the face),
 * "Theme" is the colours and the picture behind the text, "View" is what is shown (the Arabic, the translation or both, and which translations). What is set once and not while reading, the marks, the reading aids, the
 * reciter and the feedback, is not in the sheet: [ReadingSheet] ends in the way to all the settings.
 */
private enum class SheetTab(val title: String, val topics: List<SettingsTopic>) {
    Text("Text", listOf(SettingsTopic.TextSize, SettingsTopic.Fonts)),
    Theme("Theme", listOf(SettingsTopic.Theme, SettingsTopic.Background)),
    View("View", listOf(SettingsTopic.View, SettingsTopic.Translation)),
}

// The sheet stands at this share of the height that is free, at most this high, so the reader behind it stays in view and the effect of a choice is seen, and it is as tall under every tab so the tabs stay under the
// finger when one is switched. A short window (a phone on its side) has no height to spare for the reader, so the sheet takes the share of the player sheet there, up to the height at which its pages are usable.
// Where the sheet is lower than PINNED_FROM the way to the settings no longer has room to stay in place, and goes to the end of the page, which scrolls.
private const val SHEET_SHARE = 0.7f
private val SHEET_MAX = 560.dp
private const val SHORT_SHARE = 0.86f
private val USABLE_HEIGHT = 400.dp
private val PINNED_FROM = 420.dp

/**
 * The quick view switch (feature R4), the sheet that opens over the reader from the "Aa" button: the choices that are made while reading, in three tabs by kind ([SheetTab]), so nobody has to leave the text to
 * change the size, the theme or what is shown. A change applies at once and the sheet stays open, so the effect can be seen behind it. The controls are the ones of the settings pages ([TopicControls]) over the
 * same state, so the two can never disagree. A topic that carries the name of its tab says it once: its own label is left out. The way to all the settings stands at the foot, in place under every tab.
 */
@Composable
fun ReadingSheet(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    /** Opens the settings, which hold these choices and everything else; the bar above the reader has no gear of its own. */
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The sheet opens on the first tab, every time.
    var tab by remember { mutableIntStateOf(0) }
    val allSettings: @Composable () -> Unit = { TextButton("All settings", onOpenSettings, atStart = true) }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val height = minOf(maxHeight * SHEET_SHARE, SHEET_MAX).coerceAtLeast(minOf(maxHeight * SHORT_SHARE, USABLE_HEIGHT))
        val pinned = height >= PINNED_FROM
        // The frame does not scroll: the name, the tabs and the way to the settings stay in place, and only the page between them scrolls.
        SheetSurface(Modifier.height(height), scrolls = false) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuranText("How you read", QuranTheme.typography.title, modifier = Modifier.weight(1f))
                IconSymbolButton(LucideIcons.X, "Close", onClose)
            }
            UnderlineTabs(SheetTab.entries.map { it.title }, tab, { tab = it })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Each tab has its own place in the scroll and starts at the top.
                key(tab) {
                    val scroll = rememberScrollState()
                    val shown = SheetTab.entries[tab]
                    // A line that the edge of the room cuts through fades out, so a page that goes on reads as one that goes on.
                    Column(Modifier.fillMaxSize().scrollFade(scroll).verticalScroll(scroll).padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                        shown.topics.forEach { topic -> TopicControls(topic, settings, translations, onChange, alone = topic.title == shown.title) }
                        if (!pinned) allSettings()
                    }
                }
            }
            if (pinned) {
                HairlineDivider()
                allSettings()
            }
        }
    }
}
