package com.example.quran.backup

import com.example.quran.backup.file.ProtectedFile
import com.example.quran.core.settings.portable.*
import org.junit.Assert.*
import org.junit.Test
import javax.crypto.BadPaddingException

class ProtectedFileTest {
    @Test fun verifiesBeforeOpeningAndNeverReusesAFile() {
        val sample = "Private example · ü"
        val password = "a temporary test phrase"
        val sealed = ProtectedFile.seal(sample, password)
        assertEquals(sample, ProtectedFile.open(ProtectedFile.read(sealed.inputStream()), password))
        assertFalse(sealed.contentEquals(ProtectedFile.seal(sample, password)))
        assertFalse(sealed.decodeToString().contains(sample))
        assertThrows(BadPaddingException::class.java) { ProtectedFile.open(sealed, "wrong passphrase") }
        sealed[sealed.lastIndex] = (sealed.last().toInt() xor 1).toByte()
        assertThrows(BadPaddingException::class.java) { ProtectedFile.open(sealed, password) }
        assertThrows(IllegalArgumentException::class.java) { ProtectedFile.read(byteArrayOf(1,2).inputStream()) }
    }

    @Test fun consentAndWidgetMultiplicityArePreserved() {
        val date = WidgetCopy("Date", "sample", "Square")
        val file = PortableFile(1, 12, history = History(listOf("private"), emptyList()),
            position = "36:52", widgets = listOf(date, date), library = listOf("voice"))
        val copy = file.choose(setOf(Group.Widgets, Group.Position))
        assertNull(copy.history)
        assertNull(copy.library)
        assertEquals(listOf(date), copy.widgets!!.missingFrom(listOf(date)))
        assertTrue(copy.widgets!!.missingFrom(listOf(date, date)).isEmpty())
    }
}
