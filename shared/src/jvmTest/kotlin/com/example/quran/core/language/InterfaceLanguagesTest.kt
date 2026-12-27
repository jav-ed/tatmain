package com.example.quran.core.language

import com.example.quran.core.language.words.InterfaceLanguage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InterfaceLanguagesTest {
    private val before = InterfaceLanguages.phoneTag

    @AfterTest
    fun backToThePhone() { InterfaceLanguages.phoneTag = before }

    /** A phone starts in its own language only once that is complete: German is (owner, 2026-12-27), Urdu is not yet. */
    @Test
    fun aPhoneStartsOnlyInACompleteLanguage() {
        InterfaceLanguages.phoneTag = "de"
        assertEquals(InterfaceLanguage.German, InterfaceLanguages.forPhone)
        InterfaceLanguages.phoneTag = "ur"
        assertEquals(InterfaceLanguage.English, InterfaceLanguages.forPhone)
    }
}
