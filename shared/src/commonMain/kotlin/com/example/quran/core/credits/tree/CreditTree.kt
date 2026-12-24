package com.example.quran.core.credits.tree

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.creditProviderId
import com.example.quran.core.credits.requireUnique

/**
 * The thanks as a tree the reader walks: the [givers] first, one page each, then every source by kind ([categories]), a list of reciters inside the kinds that are lists of people, one page for each of the [reciters]
 * (Project_Manag/Docs/Thanks/credits_Tree.md). It is built from the inventory, the reciters and the photograph credits and types no fact of its own. A missing credit is a hard
 * error: the checks run when it is built, so a broken catalogue stops on the first test and on the page, never as a blank spot.
 */
class CreditTree private constructor(val givers: List<Giver>, val categories: List<CreditCategory>, val reciters: List<ReciterCredit>) {
    init {
        requireUnique("giver", givers.map { it.id })
        requireUnique("kind", categories.map { it.id })
        requireUnique("block", categories.flatMap { it.blocks }.map { it.entry.id } + reciters.flatMap { it.voices }.map { it.entry.id })
    }

    /** A route names a kind by its id. An id that is not here is broken data, so this stops instead of showing another page. */
    fun category(id: String): CreditCategory = categories.firstOrNull { it.id == id } ?: error("The credits have no kind '$id'. They have: ${categories.map { it.id }}")

    fun giver(id: String): Giver = givers.firstOrNull { it.id == id } ?: error("The credits have no giver '$id'. They have: ${givers.map { it.id }}")

    fun reciter(id: String): ReciterCredit = reciters.firstOrNull { it.id == id } ?: error("The credits have no reciter '$id'")

    companion object {
        /** [pictures] are the photograph credits the app holds (they must be loaded), [reciters] the voices it can play. */
        fun create(inventory: CreditInventory, pictures: Collection<PictureCredit>, reciters: List<Reciter> = Reciters.all): CreditTree {
            val credits = reciterCredits(reciters, pictures, inventory)
            val tree = CreditTree(givers(inventory, reciters), creditCategories(inventory, credits), credits)
            // The inventory thanks every provider once it is listed; the tree has to carry each of them to a page too.
            val thanked = tree.categories.flatMap { it.blocks }.mapNotNull { it.entry.providerId } + credits.flatMap { it.voices }.mapNotNull { it.entry.providerId } + pictures.map { it.creditProviderId() }
            val unthanked = inventory.providers.map { it.id } - thanked.toSet()
            require(unthanked.isEmpty()) { "Providers of the credit inventory are thanked nowhere in the credits tree: $unthanked" }
            return tree
        }
    }
}
