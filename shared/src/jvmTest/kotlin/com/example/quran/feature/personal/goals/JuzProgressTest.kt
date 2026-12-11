package com.example.quran.feature.personal.goals

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.personal.ReadingGoal
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The thirty segments of the reading goal on the real juz tables: how much of each juz is read, which is read now, and where a goal that began in the middle of the Quran wraps. Numbers only. */
class JuzProgressTest {
    private val metadata = TanzilMetadataParser.parse(File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true))
    private val numbering = AyahNumbering(metadata)
    private val today = 20_000L

    private fun progress(done: Int, startIndex: Int = 0) =
        juzProgressOf(ReadingPlan(ReadingGoal(10, startIndex, startedOn = today), mapOf(today to done), numbering, today), numbering, metadata)

    @Test
    fun aFreshGoalHasNothingReadAndIsInTheFirstJuz() {
        val progress = progress(done = 0)
        assertEquals((1..30).toList(), progress.order)
        assertTrue(progress.fills.all { it == 0f })
        val current = assertNotNull(progress.current)
        assertEquals(1, current.juz)
        assertEquals(0, current.read)
        assertEquals(148, current.size)
    }

    @Test
    fun aPartOfTheFirstJuzFillsThatSegmentInPartAndNoOther() {
        val progress = progress(done = 80)
        assertEquals(80f / 148, progress.fills[0])
        assertTrue(progress.fills.drop(1).all { it == 0f })
        assertEquals(80, progress.current?.read)
    }

    @Test
    fun theJuzReadAreFullAndTheOneBeingReadIsInPart() {
        val firstOfThird = numbering.indexOf(metadata.juzStarts[2])
        val progress = progress(done = firstOfThird + 5)
        assertEquals(listOf(1f, 1f), progress.fills.take(2))
        assertEquals(5, progress.current?.read)
        assertEquals(3, progress.current?.juz)
        assertEquals(2, progress.current?.index)
    }

    @Test
    fun aFinishedGoalHasEverySegmentFullAndNoCurrentJuz() {
        val progress = progress(done = numbering.total)
        assertTrue(progress.fills.all { it == 1f })
        assertNull(progress.current)
    }

    // A goal that began in juz 29 walks 29, 30, 1, 2 and so on; the ayat before its start are read last, so the first segment is full only at the very end.
    @Test
    fun aGoalThatBeganInTheMiddleOfTheQuranWrapsAndStartsWithItsOwnJuz() {
        val start = numbering.indexOf(metadata.juzStarts[28]) + 10
        val early = progress(done = 100, startIndex = start)
        assertEquals(29, early.order.first())
        assertEquals(28, early.order.last())
        assertEquals(29, early.current?.juz)
        assertEquals(0, early.current?.index)
        // Nearly all of the Quran is read: the five ayat before the start are what is left, and they are in the first juz of the order.
        val late = progress(done = numbering.total - 5, startIndex = start)
        val size = late.current?.size ?: error("The goal is not finished")
        assertEquals(0, late.current?.index)
        assertEquals(size - 5, late.current?.read)
        assertEquals((size - 5).toFloat() / size, late.fills[0])
        assertTrue(late.fills.drop(1).all { it == 1f })
    }
}
