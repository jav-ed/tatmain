package com.example.quran.core.download.kinds

import com.example.quran.core.download.testPack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class RecitationIndexTest {
    @Test
    fun additionsKeepOrderAndCountSharedFilesOncePerVoice() {
        val lead = "lead" to byteArrayOf(1, 2)
        fun pack(id: String, number: Int) = testPack(lead, "$number.bin" to byteArrayOf(3), id = RecitationPacks.packId(id, number))
        val first = pack("a", 1)
        val second = pack("a", 2)
        val other = pack("ab", 1)
        val before = RecitationIndex().adding(listOf(first, other))
        val juz = testPack(lead, id = JuzPacks.packId("a", 1))
        val after = before.adding(listOf(second, juz))
        assertEquals(listOf(juz), after.juzOf("a"))
        assertEquals(emptyList(), after.juzOf("ab"))
        assertEquals(listOf(first), before["a"]?.surahs)
        assertEquals(listOf(first, second), after["a"]?.surahs)
        assertEquals(4L, after["a"]?.bytes)
        assertSame(before["ab"], after["ab"])
        assertSame(after, after.adding(listOf(testPack(lead, id = "picture:a"))))
    }
}
