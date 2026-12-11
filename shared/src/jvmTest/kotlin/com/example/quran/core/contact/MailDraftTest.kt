package com.example.quran.core.contact

import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A broken link would lose a request to take something down with no sign at all, so the link is read back the way a mail app reads it.
 */
class MailDraftTest {
    // The word "Arabic" in Arabic letters, written as escapes: any UTF-8 text would do, and no text of the Quran is typed into a test.
    private val arabicWord = "عربي"

    private fun readBack(link: String): Triple<String, String, String> {
        assertTrue(link.startsWith("mailto:"))
        val (address, query) = link.removePrefix("mailto:").split("?", limit = 2)
        val (subject, body) = query.removePrefix("subject=").split("&body=", limit = 2)
        fun decoded(part: String) = URLDecoder.decode(part, "UTF-8")
        return Triple(address, decoded(subject), decoded(body))
    }

    @Test
    fun theSupportAddressIsOneAddressAndTheLinkReadsBackToTheSameLetter() {
        val subject = "Tatmain: take something down - Photograph of $arabicWord & co?"
        val body = "Hello,\n\nWhy: 100% sure #1 = yes + more\r\nWho I am: ü ß ñ $arabicWord"
        val (address, subjectBack, bodyBack) = readBack(MailDraft(SupportContact.EMAIL, subject, body).link())
        assertEquals(SupportContact.EMAIL, address)
        assertEquals(subject, subjectBack)
        assertEquals(body.replace("\r\n", "\n"), bodyBack.replace("\r\n", "\n"))
    }

    @Test
    fun spacesAreNotPlusesAndEveryLineBreakIsCrLf() {
        val link = MailDraft(SupportContact.EMAIL, "a b", "one\ntwo\r\nthree").link()
        assertFalse("+" in link, "a mail app shows a plus as it is: $link")
        assertTrue("subject=a%20b" in link)
        assertTrue("body=one%0D%0Atwo%0D%0Athree" in link, link)
    }

    @Test
    fun aDraftThatCannotBeALetterIsRefusedWithItsReason() {
        assertFailsWith<IllegalArgumentException> { MailDraft("not an address", "s", "b") }
        assertFailsWith<IllegalArgumentException> { MailDraft(SupportContact.EMAIL, " ", "b") }
        assertFailsWith<IllegalArgumentException> { MailDraft(SupportContact.EMAIL, "s", "") }
    }
}
