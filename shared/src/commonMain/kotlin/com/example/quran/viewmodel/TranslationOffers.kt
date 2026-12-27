package com.example.quran.viewmodel

import com.example.quran.core.settings.translation.OfferedTranslations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Which languages had their one offer of a translation. An offer that was seen stays until it is answered or the app is closed, and never comes back after that. */
class TranslationOffers(private val store: OfferedTranslations, private val scope: CoroutineScope) {
    private val _past = MutableStateFlow<Set<String>>(emptySet())

    /** The languages that are not offered any more. */
    val past: StateFlow<Set<String>> = _past.asStateFlow()

    suspend fun load() { _past.value = store.load() }

    /** Only written down: the card on the screen stays. */
    fun seen(tag: String) { scope.launch { store.add(tag) } }

    fun answered(tag: String) {
        _past.value += tag
        seen(tag)
    }
}
