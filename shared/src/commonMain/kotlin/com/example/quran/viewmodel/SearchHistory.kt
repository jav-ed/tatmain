package com.example.quran.viewmodel

import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.withSearch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What was searched lately (feature N8), newest first, kept in the app's state and in the settings file. */
class SearchHistory(private val holder: AppStateHolder, private val settingsStore: SettingsStore, private val scope: CoroutineScope) {
    /** Puts the search first in the recent searches. */
    fun remember(query: String) {
        val ready = holder.ready("A search cannot be remembered")
        val updated = ready.recentSearches.withSearch(query)
        if (updated == ready.recentSearches) return
        holder.show(ready.with(recentSearches = updated))
        scope.launch { settingsStore.saveRecentSearches(updated) }
    }

    fun clear() {
        val ready = holder.ready("Searches cannot be cleared")
        holder.show(ready.with(recentSearches = emptyList()))
        scope.launch { settingsStore.saveRecentSearches(emptyList()) }
    }
}
