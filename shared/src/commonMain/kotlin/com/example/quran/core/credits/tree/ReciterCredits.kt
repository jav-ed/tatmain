package com.example.quran.core.credits.tree

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciter
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.creditId
import com.example.quran.core.credits.requireUnique
import com.example.quran.core.download.model.thanksWords

/**
 * One [ReciterCredit] for each reciter of the app, in their order. The voice is thanked with the sentence of the install sheet (the source and the reciter, the du'a only when
 * the source is an Islamic institution), and what the source asks comes from the same `AudioSource` the inventory reads, so the facts are typed once. A photograph of a reciter
 * the app does not have is broken data and stops here, like a repeated id or a source the credits do not list.
 */
internal fun reciterCredits(reciters: List<Reciter>, pictures: Collection<PictureCredit>, inventory: CreditInventory): List<ReciterCredit> {
    requireUnique("reciter", reciters.map { it.id })
    val known = reciters.map { it.id }.toSet()
    val strangers = pictures.map { it.reciterId }.toSet() - known
    require(strangers.isEmpty()) { "Photograph credits name reciters the app does not have: $strangers" }
    val photographs = pictures.groupBy { it.reciterId }
    return reciters.map { reciter ->
        val source = reciter.source
        require(source.provider.creditInApp) { "The recitation of ${reciter.name} comes from ${source.provider.displayName}, which the credits do not list. Credit it or move the recitation." }
        val voice = CreditBlock(voiceEntry(reciter), thanksWords(listOf(source.provider.displayName, reciter.name), source.provider.islamicInstitution))
        ReciterCredit(
            reciter,
            sources = listOf(source.provider),
            voices = listOf(voice),
            photographs = photographs[reciter.id].orEmpty(),
        )
    }
}

private fun voiceEntry(reciter: Reciter) = CreditEntry(
    id = "voice:${reciter.id}", name = reciter.source.displayName, providerId = reciter.source.provider.creditId,
    facts = listOf(reciter.source.credit), address = reciter.source.address,
)
