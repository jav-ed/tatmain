// ORIGIN: ours. The choice, the titles and the plain words here are the app maker's own, not a provider's.
// The Arabic wording is the phrase as the named hadith gives it: pasted by the owner, never typed or changed by an agent.
// Rules and the register: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md
package com.example.quran.core.dua.ours

import com.example.quran.core.dua.DuaSource
import com.example.quran.core.dua.Origin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The checks that stop a broken file of ours. The rows are made up: plain ids and placeholder words, never a real wording. */
class OwnDuasParserTest {
    private val from = "\"from\":{\"collection\":\"A Book\",\"number\":\"7a\",\"grading\":null},"
    private val meaning = "\"meaning\":\"Plain words.\","
    private val checkedOn = ",\"checked_on\":\"2026-01-02\""

    // The parts that a test leaves out or changes are arguments, so each case reads as one difference from a good row.
    private fun checked(from: String = this.from, meaning: String = this.meaning, supplier: String = "owner", date: String = checkedOn, count: String = "100", status: String = "checked") =
        """{"id":"one","status":"$status","ours":{"title":"One",$meaning"virtue":"A short line.","count":$count},"wording":{"arabic":" placeholder wording ",$from"supplied_by":"$supplier"$date}}"""

    private val draft = """{"id":"two","status":"draft","ours":{"title":"Two","meaning":"More plain words."},"wording":{"arabic":"other placeholder","from":{"collection":"A Book","number":"8"},"supplied_by":"owner"}}"""

    private fun file(rows: String, version: Int = 1, origin: String = "ours") =
        """{"version":$version,"origin":"$origin","notice":"A notice.","category":{"id":"short","title":"Short"},"duas":[$rows]}"""

    private fun stopsWith(part: String, content: String, drafts: Drafts = Drafts.Allowed) {
        val error = assertFailsWith<RuntimeException> { OwnDuasParser.parse(content, drafts) }
        assertTrue(part in error.message.orEmpty(), "The message \"${error.message}\" does not say \"$part\"")
    }

    @Test
    fun aFileOfOursIsReadInItsOrderWithTheWordingExactAndTheOriginOurs() {
        val ours = OwnDuasParser.parse(file("${checked()},$draft"), Drafts.Allowed)

        assertEquals("short", ours.category.id)
        assertEquals(listOf("one", "two"), ours.duas.map { it.id })
        assertEquals(setOf(Origin.Ours), ours.duas.map { it.origin }.toSet())
        val one = ours.duas.first()
        assertEquals(" placeholder wording ", one.arabic) // exactly as pasted, with its spaces
        assertEquals("Plain words.", one.translation)
        assertEquals("A short line.", one.virtue)
        assertEquals(DuaSource("A Book", "7a", null), one.source)
        assertEquals(100, one.count)
        val two = ours.duas.last()
        assertNull(two.count) // a hadith that names no number: the app invents none
        assertNull(two.virtue)
        assertEquals(setOf("two"), ours.drafts)
    }

    @Test
    fun aRowThatDoesNotAddUpStopsTheLoadWithItsIdAndTheWayOut() {
        stopsWith("The short dua one has no \"wording\" block", file("""{"id":"one","status":"checked","ours":{"title":"One","meaning":"Plain."}}"""))
        stopsWith("does not say which hadith", file(checked(from = "")))
        stopsWith("has no plain meaning", file(checked(meaning = "")))
        stopsWith("is checked but has no date", file(checked(date = "")))
        stopsWith("has the date \"2026-13-40\"", file(checked(date = ",\"checked_on\":\"2026-13-40\"")))
        stopsWith("is a draft but carries", file(draft.replace("\"supplied_by\":\"owner\"", "\"supplied_by\":\"owner\",\"checked_on\":\"2026-01-02\"")))
        stopsWith("only the owner pastes wording", file(checked(supplier = "an agent")))
        stopsWith("has the status \"final\"", file(checked(status = "final")))
        stopsWith("it must be 1 or more", file(checked(count = "0")))
        stopsWith("used 2 times in the file", file("${checked()},${checked()}"))
        stopsWith("version 2", file(checked(), version = 2))
        stopsWith("only a file of ours is read here", file(checked(), origin = "provider"))
        // The two files have two readers: a field this form does not know, or the provider's list, stops with a word about the other reader.
        stopsWith("DuaCatalogParser", file(checked()).replace("\"notice\"", "\"extra\":1,\"notice\""))
        stopsWith("provider's list has another form", """{"version":2,"categories":[],"duas":[]}""")
    }

    // The gate of a public build: a draft is shown in a test build and refused in a public one, a checked row passes in both.
    @Test
    fun aDraftIsShownInATestBuildAndRefusedInAPublicOne() {
        assertEquals(setOf("two"), OwnDuasParser.parse(file(draft), Drafts.Allowed).drafts)
        stopsWith("still a draft", file(draft), Drafts.Refused)
        assertEquals(emptySet(), OwnDuasParser.parse(file(checked()), Drafts.Refused).drafts)
    }
}
