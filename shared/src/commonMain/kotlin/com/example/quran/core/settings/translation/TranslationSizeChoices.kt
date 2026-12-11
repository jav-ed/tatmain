package com.example.quran.core.settings.translation

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Applies taps immediately and serializes writes; a slower save cannot overwrite a newer choice. */
class TranslationSizeChoices(private val store: TranslationSizeStore, scope: CoroutineScope) {
    private val current = MutableStateFlow(AdditionalTranslationSizes())
    val state = current.asStateFlow()
    private val saves = Channel<AdditionalTranslationSizes>(Channel.CONFLATED)
    private var loaded = false

    init { scope.launch { for (sizes in saves) store.save(sizes) } }

    suspend fun load() {
        check(!loaded) { "Additional translation sizes have already been loaded" }
        current.value = store.load()
        loaded = true
    }

    fun adjust(id: String, sharedSize: Float, delta: Float) = change { it.adjusted(id, sharedSize, delta) }
    fun followSharedSize(id: String) = change { it.followingSharedSize(id) }
    fun zoom(ids: List<String>, factor: Float) = change { it.zoomed(ids, factor) }

    private fun change(update: (AdditionalTranslationSizes) -> AdditionalTranslationSizes) {
        check(loaded) { "Cannot change additional translation sizes before the saved choices are loaded" }
        val changed = update(current.value)
        if (changed == current.value) return
        current.value = changed
        check(saves.trySend(changed).isSuccess) { "Cannot save additional translation sizes: the persistence channel is closed" }
    }
}

val LocalTranslationSizeChoices = staticCompositionLocalOf<TranslationSizeChoices> {
    error("Additional translation sizes need the app's loaded TranslationSizeChoices provider")
}
