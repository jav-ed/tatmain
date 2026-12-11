package com.example.quran.feature.dua

import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.dua.DuaCatalogParser
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DuaEmblemsTest {
    // The nine ids of the topics in Quran.com's list, as the held duas file carries them (Code/Development/Duas/dua_facts.py prints them).
    private val topicIds = listOf(
        "essentials", "prophet-duas", "worship-reflection", "family-community", "forgiveness-mercy",
        "guidance-knowledge", "protection-hardship", "provision-gratitude", "hereafter-duas",
    )

    // A list of the given topics, one dua each. The rows are made up (plain titles), and their places are only numbers.
    private fun catalog(vararg ids: String): DuaCatalog {
        val categories = ids.joinToString(",") { """{"id":"$it","title":"Topic $it"}""" }
        val duas = ids.joinToString(",") { """{"id":"dua-$it","category":"$it","title":"Dua of $it","quran":["1:1"]}""" }
        return DuaCatalogParser.parse("""{"version":2,"categories":[$categories],"duas":[$duas]}""", testMetadata(ayahCount = 20))
    }

    @Test
    fun theNineTopicsEachHaveTheirOwnEmblemAndTogetherUseAllOfThem() {
        val emblems = topicIds.map(::emblemOfTopic)
        assertEquals(topicIds.size, emblems.toSet().size, "Two topics share an emblem: $emblems")
        assertEquals(EmblemKind.entries.toSet(), emblems.toSet(), "An emblem is drawn but no topic shows it")
    }

    @Test
    fun aTopicWithoutAnEmblemStopsWithItsIdNamed() {
        val message = assertFailsWith<IllegalStateException> { emblemOfTopic("a-tenth-topic") }.message!!
        assertTrue(message.contains("'a-tenth-topic'"), "The message must name the topic id, got: $message")
        assertTrue(message.contains("emblemOfTopic"), "The message must say where to add the emblem, got: $message")
    }

    // The check made when a list is read: the nine topics pass, and a tenth stops the load with its id, before any tile is drawn.
    @Test
    fun aListWithATopicThatHasNoEmblemStopsTheLoadWithItsId() {
        requireTopicEmblems(catalog(*topicIds.toTypedArray()))

        val error = assertFailsWith<IllegalStateException> { requireTopicEmblems(catalog("essentials", "a-tenth-topic")) }
        assertTrue("a-tenth-topic" in error.message.orEmpty(), "The message \"${error.message}\" does not name the topic")
    }
}
