package com.example.quran.core.prayer.adhan.words

import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.prayer.adhan.words.ours.AdhanWordsParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The words of the adhan and the phrase times are ours: a public build shows only what the owner has checked, a test or debug build shows the drafts too, and a file in another form stops the load. The
 * Arabic here is a made-up Latin stand-in: the Arabic of the adhan is cut by script from the hadith and never typed, also not in a test.
 */
class AdhanWordsParserTest {
    private fun words(vararg rows: String) = """{"version":1,"origin":"ours","notice":"Our words.","category":{"id":"adhan","title":"The adhan"},"duas":[${rows.joinToString(",")}]}"""

    private fun row(id: String, status: String, suppliedBy: String = "source") =
        """{"id":"$id","status":"$status","ours":{"title":"$id title","meaning":"$id meaning"},"wording":{"arabic":"$id as cut","from":{"collection":"Abu Dawud","number":"499","grading":"Hasan Sahih","text":"https://example.org/499.json","words":"1-2"},"supplied_by":"$suppliedBy"}}"""

    private fun times(vararg voices: String) = """{"version":1,"origin":"ours","notice":"Our measure.","voices":{${voices.joinToString(",")}}}"""

    private fun voice(id: String, status: String) =
        """"$id":{"status":"$status","phrases":[{"phrase":"one","start_ms":1000,"end_ms":5000},{"phrase":"two","start_ms":6000,"end_ms":9000}]}"""

    @Test
    fun aPublicBuildLeavesTheDraftsOutAndATestBuildShowsThem() {
        val file = words(row("one", "checked"), row("two", "draft"))
        assertEquals(listOf("one"), AdhanWordsParser.words(file, Drafts.Refused).phrases.map { it.id })
        assertEquals(listOf("one", "two"), AdhanWordsParser.words(file, Drafts.Allowed).phrases.map { it.id })
        val both = times(voice("checked-voice", "checked"), voice("draft-voice", "draft"))
        assertEquals(setOf("checked-voice"), AdhanWordsParser.times(both, Drafts.Refused).keys)
        assertEquals(setOf("checked-voice", "draft-voice"), AdhanWordsParser.times(both, Drafts.Allowed).keys)
    }

    @Test
    fun arabicSuppliedByAnyoneButTheSourceStopsTheLoad() {
        val error = assertFailsWith<IllegalArgumentException> { AdhanWordsParser.words(words(row("one", "checked", suppliedBy = "agent")), Drafts.Allowed) }
        assertTrue("never typed by an agent" in error.message.orEmpty())
    }

    @Test
    fun aFileInAnotherFormStopsTheLoad() {
        assertFailsWith<IllegalStateException> { AdhanWordsParser.words("""{"version":1,"categories":[]}""", Drafts.Allowed) }
        assertFailsWith<IllegalArgumentException> { AdhanWordsParser.words(words(row("one", "unsure")), Drafts.Allowed) }
    }

    @Test
    fun thePhraseAtAMomentIsTheOneCalledOrTheOneJustCalledInTheBreathAfterIt() {
        val timed = AdhanWordsParser.times(times(voice("v", "checked")), Drafts.Refused).getValue("v")
        assertEquals("one", timed.phraseAt(0).id)
        assertEquals("one", timed.phraseAt(3000).id)
        assertEquals("one", timed.phraseAt(5500).id)
        assertEquals("two", timed.phraseAt(6000).id)
        assertEquals("two", timed.phraseAt(20_000).id)
    }
}
