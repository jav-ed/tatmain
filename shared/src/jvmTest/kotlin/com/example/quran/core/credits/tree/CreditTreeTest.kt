package com.example.quran.core.credits.tree

import com.example.quran.core.audio.AudioSource
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.sections.AYAH_TIMES_CREDIT
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.sections.INDO_PAK_CREDIT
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
        assertEquals(listOf("text", "recitations", "readings", "photographs", "adhan", "fonts", "prayer", "software"), tree.categories.map { it.id })
        assertEquals(Reciters.all.map { it.id }, tree.reciters.map { it.id })
        assertEquals(pictures.size, tree.reciters.sumOf { it.photographs.size })
        assertTrue(tree.reciters.all { it.voices.isNotEmpty() && it.voices.all { block -> block.thanks != null } })
        // One source and one block for every voice since Al-Muaiqly's four ayat from EveryAyah went with his move to MP3Quran (2026-12-02).
        assertTrue(tree.reciters.all { it.sources.size == 1 && it.voices.size == 1 })
        assertEquals(listOf(DataProvider.MP3Quran), tree.reciter(Reciters.Muaiqly.id).sources)
    }

    /**
     * The bundled credits hold no face: the list arrives from our server after the install, so the page crashed on phones while every test was green (0.14 and 0.15, found 2026-12-24).
     * One face of a person and one of the Presidency of the two Holy Mosques, which is thanked under its own id.
     */
    @Test
    fun theFacesFromOurServerHaveTheirPlaceInTheTree() {
        fun face(reciterId: String, from: String) = PictureCredit(reciterId, "$reciterId.webp", "No licence", "", from, "https://example.org", objectPath = "reciters/faces/$reciterId.webp", changes = "Cropped")
        val faces = listOf(face(Reciters.Husary.id, "Someone"), face(Reciters.Muaiqly.id, "${DataProvider.TwoHolyMosques.displayName}, a page"))
        val withFaces = CreditInventory.create(runBlocking { QuranRepository().bundledTranslations() }, pictures + faces, voices)
        val tree = CreditTree.create(withFaces, pictures + faces)
        assertTrue(faces.all { it in tree.reciter(it.reciterId).photographs })
        assertTrue("None of them carries a licence" in tree.category("photographs").intro.orEmpty())
    }

    /** Benefit 7: a provider with the du'a that was added without its line would be left off the thanks page, and no other check looks at that page. */
    @Test
    fun everyIslamicInstitutionIsAGiverOfTheThanksPageAndNobodyElseIs() {
        val tree = CreditTree.create(inventory, pictures)
        assertEquals(inventory.providers.filter { it.islamicInstitution }.map { it.id }.toSet(), tree.givers.map { it.id }.toSet())
        assertEquals(DataProvider.Tanzil.displayName, tree.givers.first().name)
    }

    /** Benefit 7: the givers' pages say one sentence of each thing, but the permission of QuranWBW and the licence of QUD ask for their credit whole. */
    @Test
    fun aCreditWithAConditionIsNeverShownInPart() {
        val conditioned = inventory.sections.flatMap { it.entries }.filter { it.id in setOf(INDO_PAK_CREDIT, AYAH_TIMES_CREDIT) }
        assertEquals(2, conditioned.size)
        val shown = CreditTree.create(inventory, pictures).givers.flatMap { it.gifts }.filterIsInstance<Gift.Block>().map { it.entry }
        for (whole in conditioned) assertTrue(shown.filter { it.id == whole.id }.all { it == whole }, "The credit '${whole.id}' is cut on its giver's page")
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
