package com.example.quran.core.credits.tree

import com.example.quran.core.audio.AudioSource
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The tree of the credits built from what the build really shipped: a reciter, a photograph or a provider that was added without its credit stops here, before a reader finds a blank spot
 * (Project_Manag/Docs/Thanks/credits_Tree.md). The three other tests break one check each on purpose, so a check cannot be weakened without a test saying so.
 */
class CreditTreeTest {
    private val pictures: List<PictureCredit> = runBlocking { ReciterPictures.load().allCredits }
    private val voices: List<AdhanVoice> = runBlocking { AdhanVoices.load() }
    private val inventory = CreditInventory.create(runBlocking { QuranRepository().bundledTranslations() }, pictures, voices)

    @Test
    fun theRealCatalogueMakesAWholeTreeWithEveryReciterAndEveryPhotograph() {
        val tree = CreditTree.create(inventory, pictures)
        assertEquals(listOf("text", "recitations", "photographs", "adhan", "fonts", "prayer", "software"), tree.categories.map { it.id })
        assertEquals(Reciters.all.map { it.id }, tree.reciters.map { it.id })
        assertEquals(pictures.size, tree.reciters.sumOf { it.photographs.size })
        assertTrue(tree.reciters.all { it.voices.isNotEmpty() && it.voices.all { block -> block.thanks != null } })
        // One source and one block for every voice since Al-Muaiqly's four ayat from EveryAyah went with his move to MP3Quran (2026-12-02).
        assertTrue(tree.reciters.all { it.sources.size == 1 && it.voices.size == 1 })
        assertEquals(listOf(DataProvider.MP3Quran), tree.reciter(Reciters.Muaiqly.id).sources)
    }

    @Test
    fun aPhotographOfAReciterTheAppDoesNotHaveStopsTheTree() {
        val stranger = PictureCredit("nobody", "nobody.webp", "CC BY 4.0", "https://creativecommons.org/licenses/by/4.0", "Someone", "https://commons.wikimedia.org/wiki/File:Nobody.jpg")
        val failure = assertFailsWith<IllegalArgumentException> { CreditTree.create(inventory, pictures + stranger) }
        assertTrue("nobody" in failure.message.orEmpty(), failure.message)
    }

    @Test
    fun aReciterIdUsedTwiceStopsTheTree() {
        val failure = assertFailsWith<IllegalArgumentException> { CreditTree.create(inventory, pictures, Reciters.all + Reciters.Husary) }
        assertTrue(Reciters.Husary.id in failure.message.orEmpty(), failure.message)
    }

    @Test
    fun aProviderNoPageThanksStopsTheTree() {
        // Without the voices of MP3Quran.net nothing in the tree carries its thanks, though the inventory lists it.
        val onlyIslamicNetwork = Reciters.all.filter { it.source == AudioSource.AlQuranCloud }
        val failure = assertFailsWith<IllegalArgumentException> { CreditTree.create(inventory, pictures.filter { p -> onlyIslamicNetwork.any { it.id == p.reciterId } }, onlyIslamicNetwork) }
        assertTrue(DataProvider.MP3Quran.name in failure.message.orEmpty(), failure.message)
    }
}
