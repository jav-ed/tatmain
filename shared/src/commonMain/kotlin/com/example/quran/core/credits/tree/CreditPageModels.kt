package com.example.quran.core.credits.tree

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciter
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.SharedCountsText

/**
 * One source block as a page shows it: the entry's facts and the thanks worded for it. The words come from `thanksWords`, so a page and the
 * install sheet cannot say different things (Project_Manag/Docs/Brand/thanks_And_Dua.md).
 */
data class CreditBlock(val entry: CreditEntry, val thanks: String?)

/**
 * A reciter as the credits know them: [sources] who share the voice (the first is the main one, a second one gave a few files), the [voices] block of each
 * and the [photographs] of the reciter. No photograph is fine, the app shows its mark then; a photograph of someone else is not (the tree stops on it).
 */
class ReciterCredit(val reciter: Reciter, val sources: List<DataProvider>, val voices: List<CreditBlock>, val photographs: List<PictureCredit>) {
    init {
        require(sources.isNotEmpty() && voices.size == sources.size) { "The voice of ${reciter.name} needs one block for each of its sources (${sources.size}), it has ${voices.size}" }
        require(photographs.all { it.reciterId == reciter.id }) { "A photograph of another reciter is among the photographs of ${reciter.name}" }
    }

    val id: String get() = reciter.id

    /** The caption under the name in a list of reciters, by what that list is about. */
    fun caption(shows: ReciterCaption): String = when (shows) {
        // Who shares the voice. The recitation the source names ("Rewayat Hafs A'n Assem - Murattal") is on the page of the reciter: down a list of ninety rows it would be the same line over and over.
        ReciterCaption.Voice -> sources.map { it.displayName }.joinedWithAnd()
        ReciterCaption.Photographs -> SharedCountsText.photographs(photographs.size)
    }
}

/** What the caption of a reciter's row says: the voice (the recitations) or the photographs (the list of those who have one). */
enum class ReciterCaption { Voice, Photographs }

/** A piece of a kind's page, shown in the order given. [label] is the gold label over it, null when the title of the page says enough. */
sealed interface CreditPart {
    val label: String?

    /** Source blocks, shown on the page itself. */
    data class Blocks(override val label: String?, val blocks: List<CreditBlock>) : CreditPart {
        init { require(blocks.isNotEmpty()) { "A part of the credits without a block (label: $label)" } }
    }

    /** A list of reciters with a row each, which opens the page of the reciter. [shows] is the caption under each name, [note] the line under the list, [address] a link under it. */
    data class ReciterList(override val label: String?, val rows: List<ReciterCredit>, val shows: ReciterCaption = ReciterCaption.Voice, val note: String? = null, val address: String? = null) : CreditPart {
        init { require(rows.isNotEmpty()) { "A list of reciters in the credits without a reciter (label: $label)" } }
    }
}

/**
 * A kind of the hub: [summary] is the line under its name, [intro] the lines above its first part. A kind that is only a list of people opens as that list,
 * a kind with a few sources shows its blocks on its own page.
 */
data class CreditCategory(val id: String, val title: String, val summary: String, val intro: String?, val parts: List<CreditPart>) {
    init {
        require(id.isNotBlank() && title.isNotBlank() && summary.isNotBlank()) { "A credits kind needs an id, a title and a summary: '$id'" }
        require(parts.isNotEmpty()) { "The credits kind '$id' has nothing in it" }
    }

    /** Every source block on the page of the kind, in the order shown. */
    val blocks: List<CreditBlock> get() = parts.filterIsInstance<CreditPart.Blocks>().flatMap { it.blocks }
}
