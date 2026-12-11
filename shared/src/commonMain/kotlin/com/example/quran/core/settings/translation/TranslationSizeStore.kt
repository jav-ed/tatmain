package com.example.quran.core.settings.translation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** A versioned key in the existing preferences file; no text, catalogue rows or personal data are copied. */
class TranslationSizeStore(private val store: DataStore<Preferences>) {
    suspend fun load(): AdditionalTranslationSizes {
        // Migration: the former shared size remains in force until an additional source gets its own size.
        val encoded = store.data.first()[SIZES] ?: return AdditionalTranslationSizes()
        if (encoded.isEmpty()) return AdditionalTranslationSizes()
        val sizes = linkedMapOf<String, Float>()
        encoded.lines().forEachIndexed { index, line ->
            val fields = line.split('\t')
            check(fields.size == 2) { "Saved additional translation sizes, row ${index + 1}: expected source id and size separated by one tab" }
            val (id, number) = fields
            check(id !in sizes) { "Saved additional translation sizes contain source $id twice (row ${index + 1})" }
            sizes[id] = number.toFloatOrNull() ?: error("Saved additional translation $id has an unreadable size '$number' (row ${index + 1})")
        }
        return AdditionalTranslationSizes(sizes)
    }

    suspend fun save(sizes: AdditionalTranslationSizes) {
        val encoded = sizes.overrides.entries.sortedBy { it.key }.joinToString("\n") { (id, size) -> "$id\t$size" }
        store.edit { it[SIZES] = encoded }
    }

    private companion object { val SIZES = stringPreferencesKey("additional_translation_sizes_v1") }
}
