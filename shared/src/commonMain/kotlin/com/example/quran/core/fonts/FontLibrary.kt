package com.example.quran.core.fonts

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.settings.ReadingSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException

class FontSnapshot(
    val checked: Boolean = false,
    val families: Map<LatinFont, FontFamily> = emptyMap(),
    val problems: Map<LatinFont, String> = emptyMap(),
) {
    fun missing(settings: ReadingSettings): List<LatinFont> = settings.selectedOptionalFonts().filter { it !in families }
    fun available(font: LatinFont): Boolean = font !in FontCatalog.optional || font in families
}

val LocalDownloadedFonts = staticCompositionLocalOf { FontSnapshot() }

/** Verified in-memory families, independent of network access. Selections are protected until their replacement is saved. */
class FontLibrary(private val store: DownloadStore?, private val scope: CoroutineScope, private val fontLoadingRoot: String? = store?.root?.toString()) {
    private val _state = MutableStateFlow(FontSnapshot())
    val state = _state.asStateFlow()
    var catalog: List<FontPack> = emptyList()
        private set
    private var center: DownloadCenter? = null
    private var saved = emptySet<LatinFont>()
    private var chosen = emptySet<LatinFont>()

    suspend fun load(settings: ReadingSettings) {
        saved = settings.selectedOptionalFonts().toSet()
        chosen = saved
        catalog = FontCatalog.load()
        refresh()
    }

    fun follow(downloads: DownloadCenter) {
        center = downloads
        protectSelections()
        scope.launch {
            // Observe disk availability too: a removal can finish after its queue state already changed. Audio progress does not rehash fonts.
            downloads.states.map { states -> catalog.filter { states[it.pack.id] == PackState.Ready }.map { it.font }.toSet() }
                .distinctUntilChanged().combine(downloads.availabilityRevision) { _, _ -> downloads.availableIds(AssetKind.Font) }
                .distinctUntilChanged().collect { refresh() }
        }
    }

    /** A new choice must already be loaded. Older missing choices stay intact for the explicit recovery page. */
    fun choosing(before: ReadingSettings, after: ReadingSettings) {
        val changed = buildList {
            if (before.interfaceFont != after.interfaceFont) add(after.interfaceFont)
            if (before.translationFont != after.translationFont) add(after.translationFont)
        }
        changed.forEach { font -> check(_state.value.available(font)) { "Cannot select ${font.displayName}: its verified font and original licence are not installed" } }
        changed.forEach { font -> check(center?.removalState?.value?.ids?.contains(FontCatalog.ID_PREFIX + font.name) != true) {
            "Cannot select ${font.displayName}: this download is being removed. Get it again after cleanup before selecting it."
        } }
        chosen = after.selectedOptionalFonts().toSet()
        protectSelections()
    }

    fun saved(settings: ReadingSettings) {
        saved = settings.selectedOptionalFonts().toSet()
        protectSelections()
    }

    private fun protectSelections() {
        center?.protect((saved + chosen).associate { font ->
            FontCatalog.ID_PREFIX + font.name to "${font.displayName} is selected for reading or the interface. Choose another face in Settings → Fonts before removing it."
        })
    }

    private suspend fun refresh() {
        val previous = _state.value
        val snapshot = withContext(Dispatchers.Default) {
            val families = mutableMapOf<LatinFont, FontFamily>()
            val problems = mutableMapOf<LatinFont, String>()
            for (entry in catalog) {
                if (store == null || !store.isReady(entry.pack)) {
                    problems[entry.font] = previous.problems[entry.font] ?: "This font is not available on this phone."
                    continue
                }
                val loaded = previous.families[entry.font]
                if (loaded != null) {
                    families[entry.font] = loaded
                    continue
                }
                try {
                    // Verify the notice too, even though only upright font bytes reach the platform's text renderer.
                    val bytes = entry.pack.files.associateWith { file -> store.readVerified(entry.pack, file) }
                    families[entry.font] = FontFamily(entry.faces.flatMap { face -> face.weights.map { weight ->
                        memoryFont("${face.file.sha256}:$weight", bytes.getValue(face.file), FontWeight(weight), face.variable, checkNotNull(fontLoadingRoot) { "Installed fonts need a platform font-loading folder" })
                    } })
                } catch (failure: DownloadFailure.ChangedAtSource) {
                    problems[entry.font] = "The downloaded font could not be verified. Get it again to continue."
                } catch (failure: IOException) {
                    store.remove(entry.pack)
                    problems[entry.font] = "The downloaded font could not be opened. Get it again to continue."
                }
            }
            FontSnapshot(checked = true, families, problems)
        }
        _state.value = snapshot
    }
}

fun ReadingSettings.selectedOptionalFonts(): List<LatinFont> = listOf(interfaceFont, translationFont).distinct().filter { it in FontCatalog.optional }
