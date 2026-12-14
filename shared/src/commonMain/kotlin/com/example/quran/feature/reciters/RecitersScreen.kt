package com.example.quran.feature.reciters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.need.NeedMemory
import com.example.quran.core.download.need.ResourceNeed
import com.example.quran.feature.reciters.sample.ReciterSamples
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.reciters.portraits.PhotographAskSheet
import com.example.quran.feature.reciters.sample.SampleButton
import com.example.quran.feature.reciters.sample.SampleState
import com.example.quran.feature.reciters.portraits.photographAskItem
import com.example.quran.core.design.components.controls.pullRingEnd
import com.example.quran.feature.reciters.portraits.rememberPhotographAsk
import com.example.quran.feature.reciters.sample.rememberReciterSamples

/**
 * The reciters, one place to see them all: the reciter of now on the one card of the page, and under it every other voice as a row with a face, a name, where its recitation stands on the
 * phone and the quiet ring that lets the reader hear a short recitation before choosing it. A tap on a voice opens its page, where it is chosen and its recitation is got. The numbers come from the
 * downloads, so a reciter that is being downloaded shows it here too.
 */
@Composable
fun RecitersScreen(
    chosenId: String,
    center: DownloadCenter?,
    player: PlaybackController,
    playerState: PlayerState,
    metadata: QuranMetadata,
    onOpen: (Reciter) -> Unit,
    onBack: () -> Unit,
    /** The asks the reader declined, and the way to decline one: the page asks about the missing photographs once (smart capture). */
    needs: NeedMemory = NeedMemory(),
    onDeclineNeed: (ResourceNeed, List<DownloadPack>) -> Unit = { _, _ -> },
    /** A test build that has no password saved yet: the ask then leads to Downloads, where it is typed. */
    needsTestPassword: Boolean = false,
    onOpenDownloads: () -> Unit = {},
) {
    // The large local catalogue joins after startup; an unfinished list does not mean a voice is unavailable.
    if (center?.catalogueReady?.collectAsState()?.value == false) {
        RecitationsLoadingPage("Reciters", onBack)
        return
    }

    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val samples = rememberReciterSamples(center, player, metadata)
    val states = center?.states?.collectAsState()
    val chosen = Reciters.byId(chosenId)
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val matches = remember(chosenId, query) {
        val words = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
        Reciters.all.filter { reciter -> reciter.id != chosenId && words.all { reciter.name.contains(it, ignoreCase = true) } }
    }

    val ask = rememberPhotographAsk(center, needs, needsTestPassword)
    var asking by rememberSaveable { mutableStateOf(false) }

    Box {
        LazyPageScaffold(title = "Reciters", onBack = onBack) {
            item(key = "intro") {
                NoWidowText(
                    "Hear a voice before you choose it. Get its recitation to listen without a connection.",
                    typography.body,
                    modifier = Modifier.padding(bottom = Spacing.l),
                    color = colors.textSecondary,
                )
            }
            ask?.let { photographAskItem(it, onAction = { if (it.needsTestPassword) onOpenDownloads() else asking = true }, onNotNow = { onDeclineNeed(it.need, it.missing) }) }
            item(key = "chosen") {
                val (sample, lines) = rowStatus(chosen, center, states, samples, playerState)
                ChosenReciterCard(chosen, lines, sample, { samples.press(chosen, playerState) }, { onOpen(chosen) })
            }
            item(key = "others") {
                QuranText("Other voices", typography.label, color = colors.ornamentText, modifier = Modifier.padding(top = Spacing.xl, bottom = Spacing.xs))
                com.example.quran.core.design.components.fields.SearchField(query, { query = it }, "Search other voices", { keyboard?.hide() }, Modifier.padding(top = Spacing.s))
            }
            if (matches.isEmpty()) item(key = "no-match") {
                QuranText("No voices match this name. Try part of the name or clear the search.", typography.body, modifier = Modifier.padding(vertical = Spacing.m))
            }
            items(matches, key = { it.id }) { reciter ->
                val (sample, lines) = rowStatus(reciter, center, states, samples, playerState)
                Column {
                    ReciterRow(reciter, lines, sample, { samples.press(reciter, playerState) }, { onOpen(reciter) })
                    HairlineDivider()
                }
            }
        }
        PhotographAskSheet(ask, asking, center) { asking = false }
    }
}

@Composable
private fun ReciterRow(reciter: Reciter, lines: List<String>, sample: SampleState, onSample: () -> Unit, onOpen: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        ReciterPortrait(reciter, 48.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameText(reciter.name, typography.body.copy(fontWeight = FontWeight.SemiBold))
            lines.forEach { ReciterLine(it, colors.textSecondary) }
        }
        SampleButton(sample, reciter.name, onSample, Modifier.pullRingEnd())
    }
}

// A change for another voice should not rebuild this row or its text.
@Composable
private fun rowStatus(
    reciter: Reciter,
    center: DownloadCenter?,
    states: State<Map<String, PackState>>?,
    samples: ReciterSamples,
    playerState: PlayerState,
): Pair<SampleState, List<String>> {
    val group = center?.recitations?.get(reciter.id)
    val count = remember(group, states) {
        derivedStateOf(structuralEqualityPolicy()) { group?.surahs?.count { states?.value?.get(it.id) == PackState.Ready } ?: 0 }
    }.value
    val sample = remember(samples, reciter, playerState, states) {
        derivedStateOf(structuralEqualityPolicy()) { samples.stateOf(reciter, playerState, states?.value.orEmpty()) }
    }.value
    return remember(reciter, group, center, sample, count) {
        val standing = when {
            sample is SampleState.Problem -> sample.words
            center == null -> null
            group == null -> onPhoneLine(0, 0, 0, offered = false)
            else -> onPhoneLine(count, group.surahs.size, group.bytes, offered = true)
        }
        // The common recording format belongs on the details page. List only the named style and status here.
        sample to listOfNotNull(reciter.details.recitation, standing)
    }
}
