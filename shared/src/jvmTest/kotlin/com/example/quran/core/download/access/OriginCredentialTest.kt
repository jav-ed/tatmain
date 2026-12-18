package com.example.quran.core.download.access

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * The password of a test build must reach our own origin and no other address (Quran_Resources: Decisions/object_Access.md). 9/10: a leak here is a leak of the shared preview password,
 * which no screen would show.
 */
class OriginCredentialTest {
    private val credential = OriginCredential("https://tatmain.example.com", "preview", "s3cret")

    @Test
    fun aRequestForTheOwnOriginGetsTheBasicHeader() {
        // "preview:s3cret" in Base64.
        assertEquals("Basic cHJldmlldzpzM2NyZXQ=", credential.authorizationFor("https://tatmain.example.com/objects/abc/file.ttf"))
    }

    @Test
    fun noOtherAddressGetsAnything() {
        val others = listOf(
            "https://tanzil.net/trans/en.sahih.txt",
            "https://tatmain.example.com.other.org/objects/abc/file.ttf",
            "https://other.org/tatmain.example.com/file.ttf",
            "https://tatmain.example.com@other.org/file.ttf",
            "https://other.org@tatmain.example.com/file.ttf",
            "https://tatmain.example.com:8443/objects/abc/file.ttf",
            "http://tatmain.example.com/objects/abc/file.ttf",
            "https://sub.tatmain.example.com/objects/abc/file.ttf",
        )
        others.forEach { assertNull(credential.authorizationFor(it), "must not send the password to $it") }
    }

    @Test
    fun theOriginIsAnHttpsHostAndNothingMore() {
        assertFailsWith<IllegalArgumentException> { OriginCredential("http://tatmain.example.com", "preview", "s3cret") }
        assertFailsWith<IllegalArgumentException> { OriginCredential("https://tatmain.example.com/objects", "preview", "s3cret") }
        assertFailsWith<IllegalArgumentException> { OriginCredential("https://user@tatmain.example.com", "preview", "s3cret") }
        assertFailsWith<IllegalArgumentException> { OriginCredential("https://tatmain.example.com", "preview", "") }
    }

    @Test
    fun thePasswordIsNotInItsPrintedForm() {
        assertFalse("s3cret" in credential.toString())
    }
}
