package com.example.quran.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pieces of the text check (SD8): the fingerprint, the list the build writes, the version line, and a changed file being found. */
class TextCheckTest {
    @Test
    fun theFingerprintIsTheSha256OfTheBytes() {
        // The standard test value for SHA-256: the three letters abc.
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256Hex("abc".encodeToByteArray()))
    }

    @Test
    fun aFileThatChangedByOneByteDoesNotMatchItsRecordedFingerprint() {
        val recorded = sha256Hex("abc".encodeToByteArray())
        assertTrue(FileCheck("a.txt", recorded, sha256Hex("abc".encodeToByteArray())).matches)
        assertFalse(FileCheck("a.txt", recorded, sha256Hex("abd".encodeToByteArray())).matches)
    }

    @Test
    fun theListTheBuildWritesIsReadLineByLine() {
        val hash = "a".repeat(64)
        val other = "b".repeat(64)
        assertEquals(listOf("one.txt" to hash, "translations/x.txt" to other), parseChecksums("one.txt|$hash\ntranslations/x.txt|$other\n"))
    }

    @Test
    fun aBrokenLineStopsTheCheck() {
        assertFailsWith<IllegalArgumentException> { parseChecksums("one.txt|tooshort\n") }
        assertFailsWith<IllegalArgumentException> { parseChecksums("one.txt\n") }
    }

    @Test
    fun theVersionIsTheLineTheFileNamesItselfBy() {
        assertEquals("Tanzil Quran Text (Uthmani, Version 1.1)", textVersion("1|1|x\n\n#  Tanzil Quran Text (Uthmani, Version 1.1)\n#\n"))
    }

    @Test
    fun aFileThatNamesNoVersionNamesNone() {
        assertNull(textVersion("1|1|x\n"))
    }

    @Test
    fun allMatchIsFalseAsSoonAsOneFileDiffers() {
        val good = FileCheck("a", "x".repeat(64), "x".repeat(64))
        val bad = FileCheck("b", "x".repeat(64), "y".repeat(64))
        assertTrue(TextCheck(ArabicCheck.NotOnPhone, listOf(good)).passes)
        assertFalse(TextCheck(ArabicCheck.NotOnPhone, listOf(good, bad)).passes)
        assertFalse(TextCheck(ArabicCheck.Broken(FileFault("a file", TextFault.NoticeMissing())), listOf(good)).passes)
    }
}
