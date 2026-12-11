package com.example.quran.viewmodel

import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.core.settings.withoutMissing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The reader's choices of how to read (layout, text, theme, translations): changing them, saving them, and keeping the translations that are shown loaded. */
class ReadingChoices(
    private val holder: AppStateHolder,
    private val settingsStore: SettingsStore,
    private val repository: QuranRepository,
    private val translations: Translations,
    private val scope: CoroutineScope,
    private val onChoosing: (ReadingSettings, ReadingSettings) -> Unit = { _, _ -> },
    private val onSaved: (ReadingSettings) -> Unit = {},
) {
    private var saveJob: Job? = null

    /** Applies a change to the reading settings and saves it. A different translation, or one more, is loaded in the background. */
    fun update(change: (ReadingSettings) -> ReadingSettings) {
        val ready = holder.ready("Settings cannot change")
        val updated = change(ready.settings)
        onChoosing(ready.settings, updated)
        val translationsChanged = updated.translationId != ready.settings.translationId || updated.extraTranslationIds != ready.settings.extraTranslationIds
        // What is still shown stays loaded, so moving or removing a translation does not flash "Loading".
        val loaded = ready.settings.shownTranslationIds.mapNotNull { id -> ready.shownTranslation(id)?.let { id to it } }.toMap()
        holder.show(
            ready.with(
                settings = updated,
                translation = updated.translationId?.let { loaded[it] },
                extraTranslations = loaded.filterKeys { it in updated.extraTranslationIds },
            ),
        )
        // Pinching the reader changes the size on every move. The screen follows at once, the file is written once the changes stop.
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(SAVE_DELAY_MILLIS)
            settingsStore.saveSettings(updated)
            onSaved(updated)
        }
        if (translationsChanged) scope.launch { loadShown(updated) }
    }

    // Reads the translations the settings show, the chosen one and the more ones, each in its own place of the state.
    suspend fun loadShown(settings: ReadingSettings) {
        settings.translationId?.let { id ->
            val translation = translations.get(id)
            // Keep the result only if the reader has not switched to another translation in the meantime.
            holder.update { current -> if (current.settings.translationId == id) current.with(translation = translation) else current }
        }
        for (id in settings.extraTranslationIds) {
            val translation = translations.get(id)
            holder.update { current -> if (id in current.settings.extraTranslationIds) current.with(extraTranslations = current.extraTranslations + (id to translation)) else current }
        }
    }

    // What the reader can choose follows what is on the phone: a translation that finished downloading is offered at once, one that was removed goes from the choices and from what is shown.
    fun followDownloads(center: DownloadCenter) {
        scope.launch {
            center.states
                .map { states -> states.filterValues { it == PackState.Ready }.keys.filter { it.startsWith(TranslationPacks.ID_PREFIX) }.toSet() }
                .distinctUntilChanged()
                .combine(center.availabilityRevision) { _, _ -> center.availableIds(AssetKind.Translation) }
                .distinctUntilChanged()
                .collect { refreshChoices() }
        }
    }

    private suspend fun refreshChoices() {
        val choices = repository.translationChoices()
        val ready = holder.readyOrNull() ?: return
        // Publish the changed source set first: it cancels a running search before cache invalidation waits for its lock.
        holder.update { it.with(translationChoices = choices) }
        val kept = ready.settings.withoutMissing(choices)
        if (kept != ready.settings) update { it.withoutMissing(choices) }
        translations.keepOnly(choices.map { it.id }.toSet())
    }
}

// How long the reading settings stay unchanged before they are written to the file.
private const val SAVE_DELAY_MILLIS = 300L
