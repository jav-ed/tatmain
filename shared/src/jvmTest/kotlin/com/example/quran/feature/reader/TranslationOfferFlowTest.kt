package com.example.quran.feature.reader

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.translation.translationToOffer
import com.example.quran.navigation.Reader
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A reader from before German, whose phone is in German: the German translation is offered while they read, once (owner, 2026-12-27). */
@OptIn(ExperimentalTestApi::class)
class TranslationOfferFlowTest : FlowTest() {
    private val before = InterfaceLanguages.phoneTag

    @AfterTest
    fun backToThePhone() { InterfaceLanguages.phoneTag = before }

    private fun read(store: SettingsStore, ready: String, flow: SkikoComposeUiTest.() -> Unit) {
        InterfaceLanguages.phoneTag = "de"
        runApp(store, ready = ready, startRoutes = listOf(Reader(1, 1)), reducedMotion = true, flow = flow)
    }

    private fun SettingsStore.translation() = runBlocking { load() }.settings.translationId

    @Test
    fun takingItChangesTheTranslationAndItIsNotOfferedAgain() {
        val store = newStore()
        read(store, OFFER) {
            onNodeWithText("Auf Deutsch lesen").performClick()
            assertMissing(OFFER)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { store.translation()?.substringBefore('.') == "de" }
        }
    }

    @Test
    fun anOfferThatWasSeenStaysAwayAfterTheNextStart() {
        val store = newStore()
        val first = store.translation()
        read(store, OFFER) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.offeredTranslations.load() } == setOf("de") }
            assertShown(OFFER)
            onNodeWithContentDescription("Nicht jetzt").performClick()
            assertMissing(OFFER)
        }
        read(store, "Zurück") { assertMissing(OFFER) }
        assertEquals(first, store.translation())
    }

    @Test
    fun nothingIsOfferedWhereNobodyWouldMissIt() {
        val german = TranslationChoice("de.probe", "German", "Probe")
        fun offer(settings: ReadingSettings, spoken: InterfaceLanguage = InterfaceLanguage.German, offered: Set<String> = emptySet()) = settings.translationToOffer(spoken, listOf(german), offered)
        assertEquals(german, offer(ReadingSettings()))
        assertNull(offer(ReadingSettings(), spoken = InterfaceLanguage.English))
        assertNull(offer(ReadingSettings(), offered = setOf("de")))
        assertNull(offer(ReadingSettings(interfaceLanguage = InterfaceLanguage.German)), "a language chosen by hand is not followed by an offer")
        assertNull(offer(ReadingSettings(translationId = null)), "who reads the Arabic alone asked for no translation")
        assertNull(offer(ReadingSettings(extraTranslationIds = listOf("de.other"))), "German is on the page already")
    }

    private companion object { const val OFFER = "Es gibt auch eine Übersetzung auf Deutsch" }
}
