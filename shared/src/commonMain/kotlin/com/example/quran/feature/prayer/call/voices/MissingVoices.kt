package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.rows.parts.TrailingAction
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.countWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanVoice

/** What the line says when voices are not on the phone: how many, in the words of the lists of downloads. */
internal fun missingWords(count: Int): String = PrayerCallPageText.missing(count)

/** The one word that asks about getting all of them, with what they come to. */
internal fun getAllWords(missing: List<AdhanVoice>): String = PrayerCallPageText.getAll(formatBytes(missing.sumOf { it.pack.bytes }))

/**
 * The question above the list when several voices are not on the phone: how many, and the one word that asks about getting them all. The ask itself is the sheet every list of downloads uses
 * (the count, the size, where they come from and under which terms), so nothing starts before the reader has seen it. One voice that is missing needs no question: its own row says Get.
 */
@Composable
internal fun MissingVoicesLine(missing: List<AdhanVoice>, onAsk: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val words: @Composable (Modifier) -> Unit = { modifier -> QuranText(missingWords(missing.size), typography.caption, color = colors.textSecondary, modifier = modifier) }
    val ask: @Composable (Modifier) -> Unit = { modifier ->
        TrailingAction(onAsk, modifier) {
            QuranText(getAllWords(missing), typography.label, color = colors.accent)
        }
    }
    // At the larger text sizes the words and the one word stand over each other: side by side, the words were left a narrow column of four short lines.
    if (isLargeText()) {
        Column(Modifier.fillMaxWidth()) {
            words(Modifier)
            ask(Modifier.align(Alignment.End))
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            words(Modifier.weight(1f))
            ask(Modifier)
        }
    }
}
