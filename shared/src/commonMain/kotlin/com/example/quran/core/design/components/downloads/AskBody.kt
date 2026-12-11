package com.example.quran.core.design.components.downloads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.License

/**
 * The ask before a download, said the same for one pack, for the whole recitation of a reciter and for the packs the reader picked: what it is and where it comes from, the terms in one line
 * with the longer text behind a tap (one for each licence when the packs have several, so the reader meets every term before the first byte) and the promise of the check. The choice is the foot of
 * the sheet, which says the size (said once); the cross of the header is the way out.
 * [facts] and [note] are our own sentences, set so that no word stands alone on their last line. The question has no scene: the rosette opens when the work begins
 * (N11, 2026-10-22: an empty outline in a question that had nothing to show took a quarter of the sheet).
 */
/**
 * The note under every offer to download (owner, 2026-12-02): we are not the provider, the app only fetches each file from its source and does not change it, and a
 * problem is welcome under Contact us. It promises no check: a file whose source gives no hash is only held to its size (PackInstaller).
 */
internal const val FROM_THEIR_SOURCE = "Files already on this phone are used again. These files are not ours: the app only fetches them from their source, unchanged. " +
    "If you notice a problem with one, please tell us under Contact us in the menu."

@Composable
internal fun AskBody(facts: String, licenses: List<License>, note: String) {
    // The question reads as the page does, from its start edge: a sheet with a scene (the work, the thanks) is centred under it, a question has none.
    // Set plainly, to the full measure like the note below: holding the last two words together broke these short lines at two thirds of the width (owner's manager, 2026-12-11).
    QuranText(facts, QuranTheme.typography.body, Modifier.fillMaxWidth())
    licenses.forEach { ExplainedText(it.short, it.long, noWidow = false) }
    NoWidowText(note, QuranTheme.typography.caption, Modifier.fillMaxWidth(), color = QuranTheme.colors.textSecondary)
}
