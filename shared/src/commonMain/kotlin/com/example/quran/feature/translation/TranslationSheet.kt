package com.example.quran.feature.translation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.levelArrival
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.*

internal const val AIDS = "Transliteration"

@Composable
internal fun BoxScope.TranslationSheet(
    visible: Boolean,
    settings: ReadingSettings,
    installed: List<TranslationChoice>,
    downloads: DownloadCenter?,
    change: ((ReadingSettings) -> ReadingSettings) -> Unit,
    dismiss: () -> Unit,
) {
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var packId by rememberSaveable { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current
    val close = {
        focus.clearFocus()
        dismiss()
    }
    fun choose(id: String?) {
        change { it.withReadingSource(id) }
        // A successful download can close both layers while the language list is already disposed.
        if (packId != null) {
            detail = null
            query = ""
            list.requestScrollToItem(0)
        }
        close()
    }
    // Preserve the filtered list while browsing editions and while the download confirmation is on top.
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = visible) {
        when {
            packId != null -> packId = null
            detail != null -> detail = null
            else -> close()
        }
    }
    SheetHost(visible && packId == null, onDismiss = close) {
        DisposableEffect(Unit) {
            onDispose {
                if (packId == null) {
                    query = ""
                    detail = null
                    list.requestScrollToItem(0)
                }
            }
        }
        val packs = downloads?.packsByKind?.get(AssetKind.Translation).orEmpty()
        val index = remember(installed, packs) { LanguageIndex(installed, packs) }
        val level = detail
        val title = level ?: "Choose a translation"
        SheetSurface(
            Modifier.fillMaxHeight(.88f).statusBarsPadding().semantics { paneTitle = title },
            scrolls = false, avoidKeyboard = true,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (level != null) {
                    IconSymbolButton(LucideIcons.ArrowLeft, "Back to languages", { detail = null }, Modifier.size(Spacing.touchTarget))
                }
                QuranText(title, QuranTheme.typography.barTitle, Modifier.weight(1f).semantics { heading() })
                IconSymbolButton(LucideIcons.X, "Close", close, Modifier.size(Spacing.touchTarget))
            }
            Box(Modifier.weight(1f).levelArrival(inDetail = level != null)) {
                if (level == null) {
                    LanguageList(index, settings, list, query, onQuery = {
                        query = it
                        list.requestScrollToItem(0)
                    }, onOpen = {
                        focus.clearFocus()
                        detail = it
                    }, onArabicOnly = { choose(null) })
                } else {
                    val aids = level == AIDS
                    val editions = remember(index, level, query) {
                        if (aids) index.aids else index.search(query).first { it.name == level }.editions
                    }
                    EditionList(editions, aids, settings, downloads, onPick = ::choose,
                        onToggle = { id -> change { it.toggleReadingAid(id) } },
                        onPack = { packId = it },
                    )
                }
            }
        }
    }
    if (downloads != null) {
        val id = packId?.let(TranslationPacks::translationId)
        // The installer can publish Ready a frame before the verified list reaches this screen.
        val usable = installed.any { it.id == id } &&
            (detail != AIDS || settings.shownTranslationIds.size < MAX_SHOWN_TRANSLATIONS)
        PackSheetLayer(downloads, packId, onClose = { packId = null },
            onUse = if (usable) { pack -> choose(TranslationPacks.translationId(pack.id)) } else null,
            useWords = if (detail == AIDS) "Show transliteration" else "Use this translation",
        )
    }
}
