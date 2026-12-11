package com.example.quran.feature.reader.share

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.setValue
import com.example.quran.core.model.SavedPassage

/**
 * Which of the two sheets that send a passage out is open, and for which passage: the choice between the text and a picture ([shareOpen] for [sharePassage]) and the card of the picture ([cardOpen] for
 * [cardPassage]). Each sheet keeps its passage after it closes, so it still has its content while it slides away. The card's translation switch and look are kept while the screen is open, so the next
 * card starts as the last one ended (feature P9). The reader holds one of these in its sheet state and the page of a dua holds another; [PassageSharingSheets] draws both alike. [start] is only where the
 * closed sheets point until the first one opens: it is never drawn.
 */
@Stable
class PassageSharingState(start: SavedPassage) {
    var shareOpen by mutableStateOf(false)
    var sharePassage by mutableStateOf(start)
        private set

    var cardOpen by mutableStateOf(false)
    var cardPassage by mutableStateOf(start)
        private set
    var cardWithTranslation by mutableStateOf(true)
    var cardLook by mutableStateOf(CardLook.Green)

    fun openShare(passage: SavedPassage) {
        sharePassage = passage
        shareOpen = true
    }

    fun openCard(passage: SavedPassage) {
        cardPassage = passage
        cardOpen = true
    }

    /** Closes whichever of the two is open (the sheets keep their passages while they slide away). */
    fun close() {
        shareOpen = false
        cardOpen = false
    }

    /** Only primitives enter saved state. The keys are the ones the reader's saved state has always used for these sheets. */
    fun toSaved(): Map<String, Any> = mapOf(
        "cardOpen" to cardOpen, "cardLook" to cardLook.name,
        "cardPassage" to cardPassage.toString(), "cardWithTranslation" to cardWithTranslation,
        "shareOpen" to shareOpen, "sharePassage" to sharePassage.toString(),
    )

    /** Takes back what [toSaved] wrote. */
    fun restoreFrom(saved: Map<String, Any?>) {
        restoreCard(saved.required("cardOpen"), SavedPassage.parse(saved.required("cardPassage")), CardLook.valueOf(saved.required("cardLook")))
        cardWithTranslation = saved.required("cardWithTranslation")
        shareOpen = saved.required("shareOpen")
        sharePassage = SavedPassage.parse(saved.required("sharePassage"))
    }

    /** Takes back a card alone, for a state saved before cards could hold a run (the reader's version 1) and before there was a choice sheet. */
    fun restoreCard(open: Boolean, passage: SavedPassage, look: CardLook) {
        cardOpen = open
        cardPassage = passage
        cardLook = look
    }

    companion object {
        /** For a screen that holds the state alone; the reader saves it inside its own sheet state with [toSaved]. */
        val Saver = mapSaver(
            save = { state: PassageSharingState -> state.toSaved() },
            restore = { saved -> PassageSharingState(SavedPassage.parse(saved.required("cardPassage"))).apply { restoreFrom(saved) } },
        )
    }
}

private inline fun <reified T> Map<String, Any?>.required(key: String): T =
    this[key] as? T ?: error("Sharing saved state '$key' requires ${T::class.simpleName}; got ${this[key]?.let { it::class.simpleName } ?: "a missing value"}")
