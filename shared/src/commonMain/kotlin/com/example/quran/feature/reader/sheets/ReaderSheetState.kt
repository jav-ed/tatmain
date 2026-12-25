package com.example.quran.feature.reader.sheets

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.mapSaver
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.feature.reader.share.CardLook
import com.example.quran.feature.reader.share.PassageSharingState

/**
 * Which sheet is open over the reader and for which place. Each sheet keeps the place it was opened for after it closes, so it still has its
 * content while it slides away. Only one sheet is asked for at a time, by the reader's own gestures. The two sheets that send a passage out
 * (the choice of text or picture, and the card) are held by [sharing], which the page of a dua holds in the same way.
 */
@Stable
class ReaderSheetState(start: AyahRef) {
    /** The sheet "Go to a surah", opened by the name of the surah on the top bar. */
    var surahsOpen by mutableStateOf(false)

    /** The ayah whose actions or compared translations are open. Notes and cards keep their own passages. */
    var actionsRef by mutableStateOf(start)
        private set
    var actionsOpen by mutableStateOf(false)
    var compareOpen by mutableStateOf(false)
    /** The reasons to write to us about the ayah of [actionsRef]. */
    var reportOpen by mutableStateOf(false)
    /** Why there is a notice at the ayah of [actionsRef] in the translation [mistakeIn]. */
    var mistakeOpen by mutableStateOf(false)
    var mistakeIn by mutableStateOf("")
        private set
    var notesOpen by mutableStateOf(false)
    var notesPassage by mutableStateOf(SavedPassage(start))
        private set

    /** The choice of text or picture and the card of the picture (feature P8 and P9), for the ayah or the run that is sent out. */
    val sharing = PassageSharingState(SavedPassage(start))

    // The collections sheet (feature P2) opens for an ayah from its actions or for a chosen run.
    var collectOpen by mutableStateOf(false)
    var collectPassage by mutableStateOf(SavedPassage(start))
        private set

    fun openActions(ref: AyahRef) {
        actionsRef = ref
        actionsOpen = true
    }

    fun openMistake(here: MistakeHere) {
        actionsRef = here.ref
        mistakeIn = here.translationId
        mistakeOpen = true
    }

    fun openNotes(ref: AyahRef) {
        openNotes(SavedPassage(ref))
    }

    fun openNotes(passage: SavedPassage) {
        notesPassage = passage
        notesOpen = true
    }

    fun openCollect(passage: SavedPassage) {
        collectPassage = passage
        collectOpen = true
    }

    companion object {
        // Only primitives/metadata enter saved state. The repository and its Quran files remain outside it.
        val Saver = mapSaver(
            save = { state: ReaderSheetState -> mapOf(
                "version" to 6, "actionsSurah" to state.actionsRef.surah, "actionsAyah" to state.actionsRef.ayah,
                "surahsOpen" to state.surahsOpen, "actionsOpen" to state.actionsOpen, "compareOpen" to state.compareOpen, "reportOpen" to state.reportOpen,
                "mistakeOpen" to state.mistakeOpen, "mistakeIn" to state.mistakeIn,
                "notesOpen" to state.notesOpen, "notesPassage" to state.notesPassage.toString(),
                "collectOpen" to state.collectOpen, "collectPassage" to state.collectPassage.toString(),
            ) + state.sharing.toSaved() },
            restore = { saved ->
                val version = saved.required<Int>("version")
                check(version in 1..6) { "Unsupported reader-sheet saved-state version: $version" }
                ReaderSheetState(AyahRef(saved.required("actionsSurah"), saved.required("actionsAyah"))).apply {
                    // Versions 1 and 2 are from before "Go to a surah": it was never open.
                    surahsOpen = if (version < 3) false else saved.required("surahsOpen")
                    actionsOpen = saved.required("actionsOpen")
                    compareOpen = saved.required("compareOpen")
                    reportOpen = if (version < 5) false else saved.required("reportOpen")
                    mistakeIn = if (version < 6) "" else saved.required("mistakeIn")
                    mistakeOpen = if (version < 6) false else saved.required("mistakeOpen")
                    notesPassage = SavedPassage.parse(saved.required("notesPassage"))
                    notesOpen = saved.required("notesOpen")
                    // Version 1 only had single-ayah cards, tied to actionsRef. This is an explicit saved-state migration.
                    if (version == 1) {
                        sharing.restoreCard(saved.required("cardOpen"), SavedPassage(actionsRef), CardLook.valueOf(saved.required("cardLook")))
                    } else {
                        sharing.restoreFrom(saved)
                    }
                    collectPassage = SavedPassage.parse(saved.required("collectPassage"))
                    collectOpen = saved.required("collectOpen")
                }
            },
        )
    }
}

private inline fun <reified T> Map<String, Any?>.required(key: String): T =
    this[key] as? T ?: error("Reader-sheet saved state '$key' requires ${T::class.simpleName}; got ${this[key]?.let { it::class.simpleName } ?: "a missing value"}")
