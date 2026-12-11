package com.example.quran.viewmodel

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.containsAyah
import com.example.quran.core.model.withSaved
import com.example.quran.core.model.withoutAyah
import com.example.quran.core.personal.PersonalData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The places the reader saved: ayat and runs of ayat (feature P1). They are in the app's state and in the database. */
class SavedPlaces(private val holder: AppStateHolder, private val personalData: PersonalData, private val scope: CoroutineScope) {
    /** Saves the ayah if no saved place holds it yet. If one does, every saved place that holds it is taken out. */
    fun toggle(ayah: AyahRef) {
        val ready = holder.ready("Ayat cannot be saved")
        change(if (ready.favorites.containsAyah(ayah)) ready.favorites.withoutAyah(ayah) else ready.favorites.withSaved(SavedPassage(ayah)))
    }

    /** Saves a run of ayat (feature P1). Saved places that lie completely inside it are taken in. */
    fun save(passage: SavedPassage) {
        val ready = holder.ready("Ayat cannot be saved")
        ready.requireExists(passage)
        change(ready.favorites.withSaved(passage))
    }

    /** Takes one saved place out, from the Saved ayat page. */
    fun remove(passage: SavedPassage) {
        val ready = holder.ready("Ayat cannot be removed")
        change(ready.favorites - passage)
    }

    private fun change(updated: Set<SavedPassage>) {
        val ready = holder.ready("Ayat cannot be saved")
        holder.show(ready.with(favorites = updated))
        scope.launch { personalData.replaceSavedPassages(updated) }
    }
}
