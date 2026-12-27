package com.example.quran.feature.downloads.kind

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.downloads.pick.PickBar
import com.example.quran.core.design.components.downloads.pick.PickSheetLayer
import com.example.quran.core.design.components.downloads.TickWhenAPackArrives
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.downloads.pick.PickRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.countWords
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.rowWords
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.feature.downloads.hub.FACT_SEPARATOR
import com.example.quran.feature.downloads.hub.onRowAction

/** What the list of a kind shows: everything, only what is on the phone, or only what can still be got. */
private enum class Show(private val labelWords: () -> String) {
    All({ DownloadsPageText.all }),
    OnPhone({ PlayerRecitersText.onThisPhone }),
    ToGet({ DownloadsPageText.toGet });

    val label: String get() = labelWords()
}

/**
 * Every pack of one kind, grouped by what [DownloadPack.detail] says (for translations the language), with a search over the names, the translators and the
 * languages, and a filter by where the pack is. A tap on a row opens its sheet, the word on the right acts at once. The list is lazy, so a kind with
 * hundreds of packs (recitations by surah, later) costs the same as one with ten.
 * "Select" at the top turns the rows into a choice of several (a ring at the start of each, "Select all" first, a bar at the foot with what is chosen and the total size); one ask
 * with the total size and the sources comes before anything starts. Back leaves the mode before it leaves the page. The word is offered only while something can still be got.
 */
@Composable
fun DownloadKindScreen(kind: AssetKind, center: DownloadCenter, onUse: ((DownloadPack) -> Unit)?, onBack: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val states by center.states.collectAsState()
    TickWhenAPackArrives(center)
    var query by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(Show.All) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val pick = rememberPickSelection()
    var asking by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    // After a search the keyboard would stay over the sheet and hide its buttons.
    LaunchedEffect(openId, asking) { if (openId != null || asking) focus.clearFocus() }
    val ofKind = center.packsByKind[kind].orEmpty()
    val here = ofKind.count { states[it.id] == PackState.Ready }
    val shown = ofKind.filter { pack ->
        val ready = states[pack.id] == PackState.Ready
        val wanted = when (show) {
            Show.All -> true
            Show.OnPhone -> ready
            Show.ToGet -> !ready
        }
        wanted && pack.matches(query)
    }
    val groups = shown.groupBy { it.shownDetail }.entries.sortedBy { it.key }
    val picked = pick.picked(ofKind, states)
    // "Select all" is for what is in view: a search that narrows the list narrows it too.
    val inView = shown.filter { states.getValue(it.id).canBePicked() }
    val allInView = inView.isNotEmpty() && inView.all { it.id in pick.chosen }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = pick.picking, onBackCompleted = { if (asking) asking = false else pick.stop() })

    Box {
        LazyPageScaffold(
            title = kind.plural,
            onBack = onBack,
            actions = {
                if (pick.picking) TextButton(SharedActionsText.cancel, pick::stop)
                else if (ofKind.any { states.getValue(it.id).canBePicked() }) TextButton(SharedActionsText.select, pick::start)
            },
            bottomBar = {
                if (pick.picking) PickBar(
                    chosen = if (picked.isEmpty()) DownloadsPageText.nothingChosen else DownloadsPageText.chosen(picked.size),
                    detail = if (picked.isEmpty()) DownloadsPageText.tapWanted else picked.totalWords(),
                    getWords = if (picked.isEmpty()) SharedActionsText.get else SharedActionsText.getThese(picked.size),
                    enabled = picked.isNotEmpty(),
                    onGet = { asking = true },
                )
            },
        ) {
            item(key = "search") {
                SearchField(query, { query = it }, hint = kind.searchHint(), modifier = Modifier.padding(bottom = Spacing.m))
            }
            item(key = "filter") {
                UnderlineTabs(Show.entries.map { it.label }, selected = show.ordinal, onSelect = { show = Show.entries[it] }, modifier = Modifier.padding(bottom = Spacing.s))
            }
            item(key = "count") {
                QuranText(DownloadsPageText.ofOnPhone(here, ofKind.size), typography.caption, color = colors.textSecondary, modifier = Modifier.padding(bottom = Spacing.s))
            }
            if (shown.isEmpty()) {
                item(key = "none") { QuranText(DownloadsPageText.nothingFits, typography.body, color = colors.textSecondary) }
            }
            if (pick.picking && inView.isNotEmpty()) {
                item(key = "select-all") {
                    Column(rowMotion()) {
                        PickRow(SharedActionsText.selectAll, "${inView.countWords()}${FACT_SEPARATOR}${formatBytes(inView.sumOf { it.bytes })}", allInView, onToggle = { pick.setAll(inView.map { it.id }, !allInView) })
                        HairlineDivider()
                    }
                }
            }
            groups.forEach { (group, packs) ->
                item(key = "group:$group") {
                    QuranText(group, typography.label, color = colors.ornamentText, modifier = Modifier.padding(top = Spacing.m))
                }
                items(packs, key = { it.id }) { pack ->
                    val state = states.getValue(pack.id)
                    Column(rowMotion()) {
                        val line = pack.rowWords(state, builtIn = pack.id in center.builtInIds)
                        if (pick.picking) {
                            val canPick = state.canBePicked()
                            PickRow(pack.title, line, picked = canPick && pack.id in pick.chosen, onToggle = if (canPick) { { pick.toggle(pack.id) } } else null)
                        } else {
                            PackRow(
                                title = pack.title,
                                line = line,
                                mark = state.mark(pack),
                                progress = state.fraction(pack),
                                action = state.actionWord(),
                                onAction = { onRowAction(center, pack, state) { openId = pack.id } },
                                onClick = { openId = pack.id },
                            )
                        }
                        HairlineDivider()
                    }
                }
            }
        }
        PackSheetLayer(center, openId, onClose = { openId = null }, onUse = onUse)
        // The ticks stay when the ask is closed: the reader may only want to look at the size again. They go when the packs are on their way.
        PickSheetLayer(asking && picked.isNotEmpty(), picked, center.isOffline(), onClose = { asking = false }, onGet = {
            asking = false
            center.getAll(picked.map { it.id })
            pick.stop()
        })
    }
}

// The hint says what the search looks at: a translation has a translator and a language, a photograph only the reciter whose face it is.
private fun AssetKind.searchHint(): String = when (this) {
    AssetKind.Translation -> DownloadsPageText.hintTranslation
    AssetKind.Font -> DownloadsPageText.hintFont
    AssetKind.Adhan -> DownloadsPageText.hintVoice
    AssetKind.Picture -> DownloadsPageText.hintReciter
    AssetKind.Background -> DownloadsPageText.hintBackground
    AssetKind.SpokenTranslation -> error("The translations read aloud are listed by language, not in a list of a kind")
    AssetKind.Recitation -> error("Recitations are listed on the page of their reciters, not in a list of a kind")
    AssetKind.QuranText -> error("The Quran text has no list of its own")
}

// The words the reader typed against the name, the translator and the language: every word must be somewhere in them, in any case.
private fun DownloadPack.matches(query: String): Boolean {
    val words = query.trim().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = listOfNotNull(title, detail, shownDetail, by).joinToString(" ")
    return words.all { haystack.contains(it, ignoreCase = true) }
}
