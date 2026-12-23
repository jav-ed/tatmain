package com.example.quran.core.audio.loudness

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** Keeps what the phone learned about the loudness of the voices, in the one preferences file: a line per voice, its id and its LUFS. */
class LoudnessStore(private val store: DataStore<Preferences>) {
    suspend fun load(): Map<String, Double> {
        val saved = store.data.first()[LEARNED] ?: return emptyMap()
        return saved.lines().associate { line ->
            val fields = line.split('\t')
            check(fields.size == 2) { "The saved loudness of the voices has a line that is not an id and a number: '$line'" }
            fields[0] to (fields[1].toDoubleOrNull() ?: error("The saved loudness of the voice ${fields[0]} is not a number: '${fields[1]}'"))
        }
    }

    suspend fun save(learned: Map<String, Double>) {
        check(learned.isNotEmpty()) { "There is no learned loudness to save" }
        store.edit { it[LEARNED] = learned.entries.sortedBy { entry -> entry.key }.joinToString("\n") { (voice, loudness) -> "$voice\t$loudness" } }
    }

    private companion object { val LEARNED = stringPreferencesKey("voice_loudness") }
}
