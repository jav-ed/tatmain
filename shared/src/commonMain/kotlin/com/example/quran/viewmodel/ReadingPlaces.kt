package com.example.quran.viewmodel

import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.withPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Where the reader is and the places the reader was at lately (feature P7). Both are kept apart from the app's state: they change as the reader scrolls, and only the home's and the
 * All surahs page's "continue" rows look at them.
 */
class ReadingPlaces(private val settingsStore: SettingsStore, private val scope: CoroutineScope) {
    private val _position = MutableStateFlow<AyahRef?>(null)
    val position: StateFlow<AyahRef?> = _position.asStateFlow()

    private val _recent = MutableStateFlow<List<AyahRef>>(emptyList())
    val recent: StateFlow<List<AyahRef>> = _recent.asStateFlow()

    /** Sets what was read from the file at launch. It is not written back. */
    fun load(position: AyahRef?, recent: List<AyahRef>) {
        _position.value = position
        _recent.value = recent
    }

    /** Remembers where the reader is, so the next launch can open there. */
    fun savePosition(position: AyahRef) {
        _position.value = position
        val places = _recent.value.withPlace(position)
        _recent.value = places
        scope.launch {
            settingsStore.savePosition(position)
            settingsStore.saveRecentPlaces(places)
        }
    }

    /** Clears the history of places. The place to continue from stays. */
    fun clearRecent() {
        _recent.value = emptyList()
        scope.launch { settingsStore.saveRecentPlaces(emptyList()) }
    }
}
